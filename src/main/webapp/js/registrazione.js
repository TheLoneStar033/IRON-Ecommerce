/*
 * Registration form: instant inline validation + live email/username availability
 * check with the Fetch API (JSON from /api/disponibilita).
 * The rules mirror it.unisa.iron.util.Validator; the server re-checks everything.
 * No alert(): every message is written next to its field.
 */
"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("form-registrazione");
    if (!form) {
        return;
    }

    const RULES = {
        nome:     { re: /^[\p{L}' -]{1,80}$/u, msg: "Inserisci un nome valido (solo lettere, max 80 caratteri)." },
        cognome:  { re: /^[\p{L}' -]{1,80}$/u, msg: "Inserisci un cognome valido (solo lettere, max 80 caratteri)." },
        username: { re: /^[A-Za-z0-9._]{3,50}$/, msg: "Da 3 a 50 caratteri: lettere, numeri, punto o trattino basso." },
        email:    { re: /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/, msg: "Inserisci un indirizzo email valido." },
        password: { re: /^(?=.*[A-Za-z])(?=.*\d).{8,128}$/, msg: "Almeno 8 caratteri, con almeno una lettera e un numero." }
    };

    const summary = document.getElementById("form-summary");

    /* availability state of the AJAX-checked fields: true, false or null (unknown) */
    const disponibile = { email: null, username: null };
    const requestSeq = { email: 0, username: 0 };
    const timers = {};

    function field(name) { return form.elements[name]; }
    function errorBox(name) { return document.getElementById("err-" + name); }

    function show(name, message, ok) {
        const input = field(name);
        const box = errorBox(name);
        box.textContent = message || "";
        box.classList.toggle("field-ok", Boolean(ok && message));
        input.classList.toggle("invalid", Boolean(message) && !ok);
        input.setAttribute("aria-invalid", message && !ok ? "true" : "false");
    }

    function value(name) {
        const v = field(name).value.trim();
        return name === "email" ? v.toLowerCase() : v;
    }

    /** Local format check. @return true if the format is valid. */
    function validate(name) {
        if (name === "conferma") {
            const ok = field("conferma").value !== "" && field("conferma").value === field("password").value;
            show("conferma", ok ? "" : "Le password non coincidono.");
            return ok;
        }
        const raw = name.startsWith("password") ? field(name).value : value(name);
        const ok = RULES[name].re.test(raw);
        if (!ok) {
            show(name, RULES[name].msg);
        } else if (!(name in disponibile)) {
            show(name, "");
        }
        return ok;
    }

    /** Asks the server if email/username is free; ignores out-of-date answers. */
    async function checkAvailability(name) {
        disponibile[name] = null;
        if (!validate(name)) {
            return;
        }
        const seq = ++requestSeq[name];
        show(name, "Verifica in corso…", true);
        try {
            const data = await fetchJson("/api/disponibilita", { campo: name, valore: value(name) });
            if (seq !== requestSeq[name]) {
                return;                       // a newer request was sent meanwhile
            }
            disponibile[name] = data.valido && data.disponibile;
            show(name, data.messaggio, disponibile[name]);
        } catch (e) {
            if (seq === requestSeq[name]) {
                disponibile[name] = null;     // unknown: the server will check on submit
                show(name, "");
            }
        }
    }

    ["nome", "cognome", "password", "conferma"].forEach(name => {
        field(name).addEventListener("blur", () => validate(name));
        field(name).addEventListener("input", () => {
            if (field(name).classList.contains("invalid")) {
                validate(name);               // clear the error as soon as it is fixed
            }
            if (name === "password" && field("conferma").value !== "") {
                validate("conferma");
            }
        });
    });

    ["email", "username"].forEach(name => {
        field(name).addEventListener("input", () => {
            clearTimeout(timers[name]);
            disponibile[name] = null;
            timers[name] = setTimeout(() => checkAvailability(name), 400);   // debounce
        });
        field(name).addEventListener("blur", () => {
            clearTimeout(timers[name]);
            if (disponibile[name] === null) {
                checkAvailability(name);
            }
        });
    });

    form.addEventListener("submit", event => {
        const names = ["nome", "cognome", "username", "email", "password", "conferma"];
        let firstInvalid = null;
        names.forEach(name => {
            let ok = validate(name);
            if (ok && disponibile[name] === false) {
                ok = false;                   // format fine, but already taken
            }
            if (!ok && !firstInvalid) {
                firstInvalid = field(name);
            }
        });
        if (firstInvalid) {
            event.preventDefault();
            summary.textContent = "Correggi i campi evidenziati.";
            summary.hidden = false;
            firstInvalid.focus();
        } else {
            summary.hidden = true;
        }
    });
});
