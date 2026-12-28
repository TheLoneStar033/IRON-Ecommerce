/* IRON - shared client-side code. No alert()/confirm(): all feedback is inline. */
"use strict";

/** Base path of the web app (e.g. "/IRON"), read from the CSS link written by the JSP. */
const IRON_CTX = (() => {
    const css = document.querySelector('link[href$="/css/style.css"]');
    return css ? css.getAttribute("href").replace(/\/css\/style\.css$/, "") : "";
})();

/**
 * GET a servlet that answers with JSON, using the Fetch API.
 * Example: fetchJson("/api/disponibilita", { campo: "email", valore: "a@b.it" }).then(d => ...)
 */
async function fetchJson(path, params = {}) {
    const url = new URL(IRON_CTX + path, window.location.origin);
    Object.entries(params).forEach(([k, v]) => url.searchParams.set(k, v));
    const res = await fetch(url, { headers: { "Accept": "application/json" } });
    if (!res.ok) {
        throw new Error("HTTP " + res.status);
    }
    return res.json();
}

document.addEventListener("DOMContentLoaded", () => {
    // Close buttons on flash messages
    document.querySelectorAll(".message-close").forEach(btn => {
        btn.addEventListener("click", () => btn.closest(".message").remove());
    });

    // Inline delete confirmation (admin product list)
    document.querySelectorAll(".confirm-delete").forEach(box => {
        const open = box.querySelector(".js-confirm-open");
        const form = box.querySelector(".confirm-box");
        const cancel = box.querySelector(".js-confirm-cancel");
        open.addEventListener("click", () => {
            form.hidden = false;
            open.hidden = true;
            cancel.focus();
        });
        cancel.addEventListener("click", () => {
            form.hidden = true;
            open.hidden = false;
            open.focus();
        });
    });

    // Sort <select> in the catalog: submit as soon as the choice changes
    document.querySelectorAll(".js-autosubmit").forEach(sel => {
        sel.addEventListener("change", () => sel.form.submit());
    });

    // Payment-method forms outside checkout (profile): show only the boxes of the chosen type
    document.querySelectorAll("form.js-pagform").forEach(form => {
        const sync = () => {
            const checked = form.querySelector('input[name="pag_tipo"]:checked');
            const tipo = checked ? checked.value : "CARTA";
            form.querySelectorAll(".pag-box").forEach(box => {
                const show = box.dataset.pag === tipo;
                box.hidden = !show;
                box.querySelectorAll("input").forEach(i => { i.disabled = !show; });
            });
            form.querySelectorAll(".tab").forEach(t => t.classList.toggle("tab-active", t.querySelector("input").checked));
        };
        form.querySelectorAll('input[name="pag_tipo"]').forEach(r => r.addEventListener("change", sync));
        sync();
    });

    // Invoice: print button (the browser's dialog also offers "Save as PDF")
    document.querySelectorAll(".js-print").forEach(btn => {
        btn.addEventListener("click", () => window.print());
    });

    initSearchSuggestions();
});

/**
 * Live suggestions under the header search box (Fetch + JSON from /api/suggerimenti).
 * Keyboard: Down/Up move, Enter opens the highlighted product, Escape closes.
 * Results are written with textContent (never innerHTML), so product names cannot inject HTML.
 */
function initSearchSuggestions() {
    const input = document.getElementById("search-input");
    const list = document.getElementById("search-suggestions");
    if (!input || !list) {
        return;
    }
    let timer = null;
    let seq = 0;
    let active = -1;

    function close() {
        list.hidden = true;
        list.replaceChildren();
        input.setAttribute("aria-expanded", "false");
        input.removeAttribute("aria-activedescendant");
        active = -1;
    }

    function highlight(index) {
        const items = list.querySelectorAll("li[role=option]");
        if (items.length === 0) {
            return;
        }
        active = (index + items.length) % items.length;
        items.forEach((li, i) => li.setAttribute("aria-selected", i === active ? "true" : "false"));
        input.setAttribute("aria-activedescendant", items[active].id);
    }

    function render(results, query) {
        list.replaceChildren();
        if (results.length === 0) {
            const li = document.createElement("li");
            li.className = "suggestion-empty";
            li.textContent = "Nessun prodotto per \u201C" + query + "\u201D";
            list.appendChild(li);
        }
        results.forEach((r, i) => {
            const li = document.createElement("li");
            li.id = "sugg-" + i;
            li.setAttribute("role", "option");
            li.setAttribute("aria-selected", "false");
            const a = document.createElement("a");
            a.href = IRON_CTX + "/prodotto?id=" + encodeURIComponent(r.id);
            const name = document.createElement("span");
            name.textContent = r.nome;
            const price = document.createElement("span");
            price.className = "suggestion-price";
            price.textContent = r.prezzo;
            a.append(name, price);
            li.appendChild(a);
            list.appendChild(li);
        });
        list.hidden = false;
        input.setAttribute("aria-expanded", "true");
        active = -1;
    }

    async function search() {
        const q = input.value.trim();
        if (q.length < 2) {
            close();
            return;
        }
        const mySeq = ++seq;
        try {
            const results = await fetchJson("/api/suggerimenti", { q: q });
            if (mySeq === seq && input.value.trim() === q) {
                render(results, q);
            }
        } catch (e) {
            close();   // suggestions are optional: the normal search still works
        }
    }

    input.addEventListener("input", () => {
        clearTimeout(timer);
        timer = setTimeout(search, 250);   // debounce
    });

    input.addEventListener("keydown", e => {
        if (list.hidden) {
            return;
        }
        if (e.key === "ArrowDown") {
            e.preventDefault();
            highlight(active + 1);
        } else if (e.key === "ArrowUp") {
            e.preventDefault();
            highlight(active - 1);
        } else if (e.key === "Enter" && active >= 0) {
            e.preventDefault();
            list.querySelectorAll("li[role=option] a")[active].click();
        } else if (e.key === "Escape") {
            close();
        }
    });

    document.addEventListener("click", e => {
        if (!input.form.contains(e.target)) {
            close();
        }
    });
}
