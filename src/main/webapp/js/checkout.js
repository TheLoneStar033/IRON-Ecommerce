/*
 * Checkout page: shows/hides the "new address" and "new payment method" blocks,
 * the payment-type boxes, updates the total when the shipping type changes,
 * and prevents a double click on "Conferma e paga".
 * Without JavaScript every block stays visible and the form still works.
 */
"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("form-checkout");
    if (!form) {
        return;
    }

    // ---- "Nuovo indirizzo" / "Nuovo metodo" sub-forms
    function syncSubform(radioName, targetId) {
        const target = document.getElementById(targetId);
        const checked = form.querySelector('input[name="' + radioName + '"]:checked');
        const show = checked && checked.value === target.dataset.showWhen;
        target.hidden = !show;
        // hidden fields must not block anything: disable them so they are not sent
        target.querySelectorAll("input").forEach(i => { i.disabled = !show; });
        if (show && radioName === "metodo") {
            syncPagTipo();
        }
    }
    ["indirizzo", "metodo"].forEach(name => {
        const radios = form.querySelectorAll('input[name="' + name + '"]');
        if (radios.length === 0) {
            return;
        }
        const targetId = radios[0].dataset.target;
        radios.forEach(r => r.addEventListener("change", () => syncSubform(name, targetId)));
        syncSubform(name, targetId);
    });

    // ---- payment type boxes (card / PayPal / bank transfer)
    function syncPagTipo() {
        const checked = form.querySelector('input[name="pag_tipo"]:checked');
        const tipo = checked ? checked.value : "CARTA";
        const subformHidden = document.getElementById("nuovo-metodo").hidden;
        form.querySelectorAll(".pag-box").forEach(box => {
            const show = box.dataset.pag === tipo;
            box.hidden = !show;
            box.querySelectorAll("input").forEach(i => { i.disabled = !show || subformHidden; });
        });
        form.querySelectorAll(".tab").forEach(t => t.classList.toggle("tab-active", t.querySelector("input").checked));
    }
    form.querySelectorAll(".js-pagtipo").forEach(r => r.addEventListener("change", syncPagTipo));
    syncPagTipo();

    // ---- total updates with the shipping choice (same values the server computes)
    const totale = document.getElementById("summary-totale");
    const speseLabel = document.getElementById("summary-spese");
    const euro = new Intl.NumberFormat("it-IT", { style: "currency", currency: "EUR" });
    function syncTotale() {
        const sel = form.querySelector(".js-spedizione:checked");
        if (!sel) {
            return;
        }
        const subtot = Math.round(parseFloat(totale.dataset.subtotale) * 100);
        const spese = Math.round(parseFloat(sel.dataset.spese) * 100);
        speseLabel.textContent = sel.dataset.speseLabel;
        totale.textContent = euro.format((subtot + spese) / 100);
    }
    form.querySelectorAll(".js-spedizione").forEach(r => r.addEventListener("change", syncTotale));
    syncTotale();

    // ---- card number: group digits in blocks of 4 while typing
    const numero = document.getElementById("carta_numero");
    if (numero) {
        numero.addEventListener("input", () => {
            const digits = numero.value.replace(/\D/g, "").slice(0, 19);
            numero.value = digits.replace(/(.{4})/g, "$1 ").trim();
        });
    }

    // ---- no double submit (the server also rejects it with a one-time token)
    form.addEventListener("submit", () => {
        const btn = document.getElementById("btn-conferma");
        btn.disabled = true;
        btn.textContent = "Invio in corso…";
    });
});
