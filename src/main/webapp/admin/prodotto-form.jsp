<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, java.util.Map, java.math.BigDecimal, it.unisa.iron.model.Prodotto, it.unisa.iron.model.Categoria,
                 it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    Prodotto p = (Prodotto) request.getAttribute("prodotto");
    String ctx = request.getContextPath();
    if (p == null) {                       // JSP opened directly: go through the servlet
        response.sendRedirect(ctx + "/admin/prodotti?azione=nuovo");
        return;
    }
    @SuppressWarnings("unchecked") Map<String, String> errori = (Map<String, String>) request.getAttribute("errori");
    @SuppressWarnings("unchecked") List<BigDecimal> aliquote = (List<BigDecimal>) request.getAttribute("aliquote");
    @SuppressWarnings("unchecked") List<Categoria> categorie = (List<Categoria>) application.getAttribute(SessionKeys.CATEGORIE);
    boolean nuovo = p.getIdProdotto() <= 0;
    String prezzoDigitato = (String) request.getAttribute("prezzoDigitato");
    String prezzo = prezzoDigitato != null ? prezzoDigitato
                  : (nuovo && p.getPrezzo().signum() == 0) ? "" : p.getPrezzo().toPlainString().replace('.', ',');
%>
<%!
    private static String err(Map<String, String> m, String k) { return HtmlUtil.escape(m.get(k)); }
    private static String inv(Map<String, String> m, String k) { return m.containsKey(k) ? " class=\"invalid\" aria-invalid=\"true\"" : ""; }
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title><%= nuovo ? "Nuovo prodotto" : "Modifica prodotto" %> &middot; IRON Admin</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/admin-nav.jsp"><jsp:param name="sezione" value="prodotti"/></jsp:include>
    <h1><%= nuovo ? "Nuovo prodotto" : "Modifica: " + HtmlUtil.escape(p.getNome()) %></h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <%-- multipart/form-data: needed to send the image file --%>
    <form action="<%= ctx %>/admin/prodotti" method="post" enctype="multipart/form-data" class="panel product-form" novalidate>
        <input type="hidden" name="action" value="salva">
        <% if (!nuovo) { %><input type="hidden" name="id" value="<%= p.getIdProdotto() %>"><% } %>

        <div class="product-form-main">
            <label for="nome">Nome</label>
            <input type="text" id="nome" name="nome" maxlength="150" required value="<%= HtmlUtil.escape(p.getNome()) %>"<%= inv(errori, "nome") %>>
            <p class="field-error"><%= err(errori, "nome") %></p>

            <label for="descrizione">Descrizione</label>
            <textarea id="descrizione" name="descrizione" rows="7" maxlength="5000"<%= inv(errori, "descrizione") %>><%= HtmlUtil.escape(p.getDescrizione()) %></textarea>
            <p class="field-error"><%= err(errori, "descrizione") %></p>

            <div class="grid-2">
                <div>
                    <label for="categoria">Categoria</label>
                    <select id="categoria" name="categoria"<%= inv(errori, "categoria") %>>
                        <option value="">&mdash; Nessuna &mdash;</option>
                        <% if (categorie != null) for (Categoria c : categorie) { %>
                            <option value="<%= c.getIdCategoria() %>"<%= p.getIdCategoria() != null && p.getIdCategoria() == c.getIdCategoria() ? " selected" : "" %>><%= HtmlUtil.escape(c.getNome()) %></option>
                        <% } %>
                    </select>
                    <p class="field-error"><%= err(errori, "categoria") %></p>
                </div>
                <div>
                    <label for="disponibilita">Disponibilità (pezzi)</label>
                    <input type="number" id="disponibilita" name="disponibilita" min="0" max="100000" step="1" value="<%= p.getDisponibilita() %>"<%= inv(errori, "disponibilita") %>>
                    <p class="field-error"><%= err(errori, "disponibilita") %></p>
                </div>
            </div>

            <div class="grid-2">
                <div>
                    <label for="prezzo">Prezzo netto (IVA esclusa, &euro;)</label>
                    <input type="text" id="prezzo" name="prezzo" inputmode="decimal" placeholder="549,00" value="<%= HtmlUtil.escape(prezzo) %>"<%= inv(errori, "prezzo") %>>
                    <p class="field-error"><%= err(errori, "prezzo") %></p>
                </div>
                <div>
                    <label for="iva">Aliquota IVA</label>
                    <select id="iva" name="iva"<%= inv(errori, "iva") %>>
                        <% for (BigDecimal a : aliquote) { %>
                            <option value="<%= a.toPlainString() %>"<%= a.compareTo(p.getIva()) == 0 ? " selected" : "" %>><%= FormatUtil.percentuale(a) %></option>
                        <% } %>
                    </select>
                    <p class="field-error"><%= err(errori, "iva") %></p>
                </div>
            </div>
            <% if (!nuovo) { %>
                <p class="small">Prezzo attuale al pubblico: <strong><%= FormatUtil.euro(p.getPrezzoIvato()) %></strong> IVA inclusa.
                   Gli ordini già effettuati non cambiano: conservano il prezzo del momento dell'acquisto.</p>
            <% } %>
        </div>

        <div class="product-form-image">
            <span class="label">Immagine</span>
            <% if (p.getImmagine() != null) { %>
                <img src="<%= ctx %>/<%= HtmlUtil.escape(p.getImmagine()) %>" alt="Immagine attuale" class="image-preview">
                <label class="checkbox"><input type="checkbox" name="rimuovi_immagine" value="1"> Rimuovi l'immagine</label>
            <% } else { %>
                <div class="img-placeholder" aria-hidden="true">IRON</div>
            <% } %>
            <label for="immagine"><%= p.getImmagine() == null ? "Carica un'immagine" : "Sostituisci l'immagine" %></label>
            <input type="file" id="immagine" name="immagine" accept="image/jpeg,image/png,image/gif,image/webp"<%= inv(errori, "immagine") %>>
            <p class="small">JPEG, PNG, GIF o WebP, massimo 2 MB.</p>
            <p class="field-error"><%= err(errori, "immagine") %></p>
        </div>

        <div class="form-actions">
            <button type="submit" class="btn btn-primary"><%= nuovo ? "Aggiungi prodotto" : "Salva modifiche" %></button>
            <a class="btn" href="<%= ctx %>/admin/prodotti">Annulla</a>
        </div>
    </form>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
