<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.sql.*,java.util.*,java.util.stream.*" %>
<%!
/* ============================
   === Config (edit these) ===
   ============================ */
static final String JDBC_URL  = "jdbc:mysql://localhost:3306/demo_db?useSSL=false&serverTimezone=UTC";
static final String JDBC_USER = "root";       // <-- change
static final String JDBC_PASS = "password";   // <-- change
static final String JDBC_DRV  = "com.mysql.cj.jdbc.Driver";

/* ============================
   === JDBC Helpers (DAO)  ===
   ============================ */
Connection getCon() throws Exception {
    Class.forName(JDBC_DRV);
    return DriverManager.getConnection(JDBC_URL, JDBC_USER, JDBC_PASS);
}
void ensureSchema() throws Exception {
    try (Connection con = getCon();
         Statement st = con.createStatement()) {
        st.executeUpdate(
            "CREATE TABLE IF NOT EXISTS users (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " name  VARCHAR(100) NOT NULL," +
            " email VARCHAR(150) NOT NULL UNIQUE" +
            ")"
        );
    }
}
int createUser(String name, String email) throws Exception {
    String sql = "INSERT INTO users(name,email) VALUES(?,?)";
    try (Connection con = getCon();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setString(1, name);
        ps.setString(2, email);
        return ps.executeUpdate();
    }
}
int updateUser(int id, String name, String email) throws Exception {
    String sql = "UPDATE users SET name=?, email=? WHERE id=?";
    try (Connection con = getCon();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setString(1, name);
        ps.setString(2, email);
        ps.setInt(3, id);
        return ps.executeUpdate();
    }
}
int deleteUser(int id) throws Exception {
    String sql = "DELETE FROM users WHERE id=?";
    try (Connection con = getCon();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setInt(1, id);
        return ps.executeUpdate();
    }
}
Map<String,Object> findUser(int id) throws Exception {
    String sql = "SELECT id,name,email FROM users WHERE id=?";
    try (Connection con = getCon();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setInt(1, id);
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Map<String,Object> m = new HashMap<>();
                m.put("id", rs.getInt("id"));
                m.put("name", rs.getString("name"));
                m.put("email", rs.getString("email"));
                return m;
            }
            return null;
        }
    }
}
List<Map<String,Object>> findAll() throws Exception {
    String sql = "SELECT id,name,email FROM users ORDER BY id DESC";
    List<Map<String,Object>> out = new ArrayList<>();
    try (Connection con = getCon();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
            Map<String,Object> m = new HashMap<>();
            m.put("id", rs.getInt("id"));
            m.put("name", rs.getString("name"));
            m.put("email", rs.getString("email"));
            out.add(m);
        }
    }
    return out;
}

/* ================
   === Utilities ===
   ================ */
String h(String s) {  // simple HTML escape for demo
    if (s == null) return "";
    return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
            .replace("\"","&quot;").replace("'","&#39;");
}
boolean isPost(javax.servlet.http.HttpServletRequest r) {
    return "POST".equalsIgnoreCase(r.getMethod());
}
%>
<%
/* ============================
   === Controller (Servlet) ===
   ============================ */
request.setCharacterEncoding("UTF-8");
String action = request.getParameter("action");
String msg = request.getParameter("msg");
Map<String,Object> editing = null;

try {
    ensureSchema();

    if (isPost(request)) {
        if ("create".equals(action)) {
            String name = request.getParameter("name");
            String email = request.getParameter("email");
            if (name == null || name.isBlank() || email == null || !email.contains("@")) {
                msg = "Please provide a valid name and email.";
            } else {
                createUser(name.trim(), email.trim());
                response.sendRedirect("userapp.jsp?msg="+java.net.URLEncoder.encode("User created","UTF-8"));
                return;
            }
        } else if ("update".equals(action)) {
            int id = Integer.parseInt(request.getParameter("id"));
            String name = request.getParameter("name");
            String email = request.getParameter("email");
            if (name == null || name.isBlank() || email == null || !email.contains("@")) {
                msg = "Please provide a valid name and email.";
            } else {
                updateUser(id, name.trim(), email.trim());
                response.sendRedirect("userapp.jsp?msg="+java.net.URLEncoder.encode("User updated","UTF-8"));
                return;
            }
        } else if ("delete".equals(action)) {
            int id = Integer.parseInt(request.getParameter("id"));
            deleteUser(id);
            response.sendRedirect("userapp.jsp?msg="+java.net.URLEncoder.encode("User deleted","UTF-8"));
            return;
        }
    } else {
        if ("edit".equals(action)) {
            int id = Integer.parseInt(request.getParameter("id"));
            editing = findUser(id);
            if (editing == null) msg = "User not found.";
        }
    }
} catch (Exception e) {
    msg = "Error: " + e.getMessage();
}

List<Map<String,Object>> users = Collections.emptyList();
try { users = findAll(); } catch (Exception ignore) {}
%>
<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8" />
  <title>Users • Servlets & JSP • JDBC (Single File)</title>
  <style>
    body{font-family:system-ui,Arial,sans-serif;max-width:900px;margin:24px auto;padding:0 12px}
    h1{margin:0 0 12px}
    form.card, .card {border:1px solid #e2e2e2;border-radius:12px;padding:16px;margin:16px 0;box-shadow:0 1px 3px rgba(0,0,0,.04)}
    label{display:block;margin:8px 0 4px}
    input[type=text], input[type=email]{width:100%;padding:10px;border:1px solid #ccc;border-radius:8px}
    button{padding:10px 14px;border:0;border-radius:8px;cursor:pointer}
    .primary{background:#2563eb;color:white}
    .muted{background:#f3f4f6}
    table{width:100%;border-collapse:collapse}
    th,td{padding:10px;border-bottom:1px solid #eee;text-align:left}
    .row-actions{display:flex;gap:8px}
    .msg{padding:10px;border-radius:8px;background:#ecfeff;border:1px solid #a5f3fc;color:#0e7490;margin:12px 0}
    .danger{background:#fff1f2;border-color:#fecdd3;color:#be123c}
  </style>
</head>
<body>
  <h1>Users (Servlets + JSP + JDBC)</h1>
  <p class="muted card">This single JSP file handles routing, input, DB operations (MySQL), and renders the UI. Update DB creds at the top of the file.</p>

  <% if (msg != null && !msg.isBlank()) { %>
    <div class="msg"><%= h(msg) %></div>
  <% } %>

  <!-- ===== Form (Create / Edit) ===== -->
  <form class="card" method="post" action="userapp.jsp">
    <h2><%= (editing != null ? "Edit User" : "Add User") %></h2>
    <% if (editing != null) { %>
      <input type="hidden" name="action" value="update" />
      <input type="hidden" name="id" value="<%= editing.get("id") %>" />
    <% } else { %>
      <input type="hidden" name="action" value="create" />
    <% } %>

    <label>Name</label>
    <input type="text" name="name" required value="<%= editing != null ? h(String.valueOf(editing.get("name"))) : "" %>" />

    <label>Email</label>
    <input type="email" name="email" required value="<%= editing != null ? h(String.valueOf(editing.get("email"))) : "" %>" />

    <div style="margin-top:12px;display:flex;gap:8px">
      <button class="primary" type="submit"><%= (editing != null ? "Save Changes" : "Create User") %></button>
      <% if (editing != null) { %>
        <a class="muted" style="padding:10px 14px;border-radius:8px;text-decoration:none" href="userapp.jsp">Cancel</a>
      <% } %>
    </div>
  </form>

  <!-- ===== Users Table ===== -->
  <div class="card">
    <h2>All Users</h2>
    <table>
      <thead><tr><th>ID</th><th>Name</th><th>Email</th><th>Actions</th></tr></thead>
      <tbody>
      <% if (users.isEmpty()) { %>
        <tr><td colspan="4">No users yet. Add one above.</td></tr>
      <% } else {
           for (Map<String,Object> u : users) { %>
        <tr>
          <td><%= u.get("id") %></td>
          <td><%= h(String.valueOf(u.get("name"))) %></td>
          <td><%= h(String.valueOf(u.get("email"))) %></td>
          <td class="row-actions">
            <a href="userapp.jsp?action=edit&id=<%= u.get("id") %>">Edit</a>
            <form method="post" action="userapp.jsp" onsubmit="return confirm('Delete this user?')">
              <input type="hidden" name="action" value="delete">
              <input type="hidden" name="id" value="<%= u.get("id") %>">
              <button type="submit" class="danger" style="border:0;padding:6px 10px;border-radius:6px;background:#fee2e2;color:#7f1d1d">Delete</button>
            </form>
          </td>
        </tr>
      <% } } %>
      </tbody>
    </table>
  </div>

  <div class="card muted">
    <strong>DB Setup</strong>
    <pre>CREATE DATABASE demo_db CHARACTER SET utf8mb4;
USE demo_db;
/* Table is auto-created if missing */
</pre>
    <small>Credentials are at the top of this file. Add MySQL driver (mysql-connector-j) to your container.</small>
  </div>
</body>
</html>
