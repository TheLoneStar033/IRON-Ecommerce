# IRON – base skeleton (TSW 2024/25)

Java Servlet/JSP e-commerce on **Apache Tomcat 9** (javax.servlet, Servlet 4.0), MySQL via JDBC.
No frameworks. MVC Model 2: servlets never write HTML, JSPs render everything.

## Setup
1. **Database**: run `db/iron_schema.sql` in MySQL 8 (creates the `iron` DB + categories).
2. **Credentials**: copy `src/main/webapp/META-INF/context.xml.example` to `context.xml` in the same folder
   and set `username`, `password` and the port. `context.xml` is in `.gitignore`: the real password is never committed.
   The MySQL driver is already in `Tomcat 9.0/lib` (required for a container DataSource).
3. **Eclipse**: File > Import > *Existing Projects into Workspace* > `Development/IRON`.
   The server runtime must be named **Apache Tomcat v9.0** (Window > Preferences > Server >
   Runtime Environments); otherwise fix it in Project > Properties > Targeted Runtimes.
4. **First admin**: run `it.unisa.iron.model.util.CreateAdminSql` as a Java Application with args
   `username email password nome cognome`, then execute the printed INSERT in MySQL.
5. Run on Server → http://localhost:8080/IRON/

## Structure
```
db/iron_schema.sql                 approved schema (soft delete, VAT/price/address snapshots)
src/main/java/it/unisa/iron/
  model/                           JavaBeans + Carrello (session cart)
  model/dao/                       DBConnection (JNDI pool), GenericDAO, ProdottoDAO (full CRUD sample),
                                   UtenteDAO, CategoriaDAO (partial, TODO)
  control/                         servlets (Home, Catalogo, Prodotto, Carrello, Login, Logout, Registrazione),
                                   AppContextListener, SessionKeys
  control/api/                     JSON endpoints for Fetch (Disponibilita: email/username check,
                                   Suggerimenti: search-bar suggestions)
  control/account/                 servlets under /account/* (UserFilter): Checkout, Ordini, Ordine (+ /fattura), Profilo;
                                   FormDati = shared address/payment validation
  control/admin/                   servlets mapped to /admin/* (OrdiniAdminServlet, ProdottiAdminServlet)
  control/filter/                  EncodingFilter (/*), AdminFilter (/admin/*), UserFilter (/account/*)
  model/util/                      PasswordUtil (SHA-256), HtmlUtil (XSS escaping), CreateAdminSql
src/main/webapp/
  META-INF/context.xml             DataSource jdbc/iron (DBCP2 pool)
  WEB-INF/web.xml                  filter order, session config, 403/404/500 error pages
  WEB-INF/fragments/               head, header, nav, messages, footer (all via <jsp:include>)
  WEB-INF/tags/productCard.tag     product card (JSP tag file) used by home and catalog
  WEB-INF/views/                   public pages (reachable only through their servlet)
  WEB-INF/errors/                  403.jsp, 404.jsp, 500.jsp
  admin/                           admin JSPs (protected by AdminFilter)
  css/style.css                    responsive dark theme + @media print for invoices
  js/app.js                        fetchJson() helper (Fetch API), inline delete confirmation
```

## Conventions
- Every query uses `PreparedStatement`; connections are closed with try-with-resources (back to the pool).
- Print data in JSPs with `<%= HtmlUtil.escape(x) %>`.
- Messages: `SessionKeys.FLASH_SUCCESS/FLASH_ERROR` before a redirect, `FORM_ERROR` before a forward.
  `messages.jsp` shows them inline. Never use `alert()`.
- Admin "delete" product = `is_deleted = TRUE` (past orders keep a valid FK).
- Order lines copy name, net unit price and VAT; orders copy the shipping address.
- Prices: unit price with VAT is rounded to cents first, then multiplied by quantity
  (same rule in Prodotto, Carrello and DettaglioOrdine). VAT = total - taxable amount.
- Checkout = one JDBC transaction in `OrdineDAO.doSaveCompleto`: for each line an UPDATE that reduces the stock only if
  there is enough (`disponibilita >= ?`), then insert ordine/dettagli/spedizione/pagamento, commit; rollback otherwise.
- Payment is simulated: card data validated (Luhn, expiry, CVV), only the last 4 digits stored.

- Order status rules live in `Ordine.Stato.puoPassareA`: IN_ELABORAZIONE -> SPEDITO | ANNULLATO,
  SPEDITO -> CONSEGNATO. Cancelling restores the stock in one transaction (`OrdineDAO.doDelete`).

- Product images are uploaded to a folder OUTSIDE the webapp (survives redeploy/Clean):
  `<user home>/iron-uploads` by default, configurable with the `iron.uploadDir` context-param in web.xml.
  They are served by ImmagineServlet at `/immagini/<uuid>.<ext>`; only JPEG/PNG/GIF/WebP (checked on content), max 2 MB.

## Next features

