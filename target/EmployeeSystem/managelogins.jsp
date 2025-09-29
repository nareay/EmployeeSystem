<%@ page import="java.sql.*,com.zodiac.util.DBConfig" %>
<%@ page contentType="text/html;charset=UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>Manage Logins - Admin</title>
  <link rel="stylesheet" href="css/style.css">
  <style>
    table { border-collapse: collapse; width: 100%; margin-top: 20px; }
    th, td { border: 1px solid #ccc; padding: 8px; text-align: left; }
    th { background: #f0f0f0; }
    .error { color: red; }
  </style>
</head>
<body>
<div class="container">
  <header><h1>Manage User Logins</h1></header>
    <div style="text-align:right; margin-bottom:10px;">

      <a href="attendance-location.html">GPS-Attendance</a> &nbsp;&nbsp;
      <a href="attendance.html">Attendance</a> &nbsp;&nbsp;
      <a href="edit-attendance.html">Edit-Attendance</a> &nbsp;&nbsp;
      <a href="report-attendance.jsp">Report</a>&nbsp;&nbsp;
      <a href="#" id="logoutLink">Logout</a>
    </div>
  <main>
    <%
      if (session == null || !"admin".equals(session.getAttribute("role"))) {
    %>
      <p class="error">Unauthorized access. Only Admin can view this page.</p>
    <%
        return;
      }
    %>

    <a href="admin.html">⬅ Back to Admin Dashboard</a>
    <br><br>

    <h2>Existing Users</h2>
    <table>
      <tr>
        <th>ID</th><th>Email</th><th>Password</th><th>Role</th><th>Actions</th>
      </tr>
      <%
        try (Connection con = DBConfig.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, email, password, role FROM login")) {
          while (rs.next()) {
      %>
        <tr>
          <td><%= rs.getInt("id") %></td>
          <td><%= rs.getString("email") %></td>
          <td><%= rs.getString("password") %></td>
          <td><%= rs.getString("role") %></td>
          <td>
            <form method="post" action="<%=request.getContextPath()%>/api/managelogins" style="display:inline;">
              <input type="hidden" name="action" value="delete">
              <input type="hidden" name="id" value="<%= rs.getInt("id") %>">
              <button type="submit" onclick="return confirm('Delete user?')">Delete</button>
            </form>
          </td>
        </tr>
      <%
          }
        } catch (Exception e) {
          out.print("<tr><td colspan='5' class='error'>Error: " + e.getMessage() + "</td></tr>");
        }
      %>
    </table>

    <h2>Add / Update User</h2>
    <form method="post" action="<%=request.getContextPath()%>/api/managelogins">
      <input type="hidden" name="action" value="save">
      <label>ID (leave blank to create new):</label><br>
      <input type="text" name="id"><br>
      <label>Email:</label><br>
      <input type="email" name="email" required><br>
      <label>Password:</label><br>
      <input type="text" name="password" required><br>
      <label>Role:</label><br>
      <select name="role">
        <option value="employee">Employee</option>
        <option value="hr">HR</option>
        <option value="admin">Admin</option>
      </select><br><br>
      <button type="submit">Save</button>
    </form>
  </main>
</div>

<script>
// Logout link — server-side session logout endpoint
  document.getElementById("logoutLink").href = window.location.origin + "/EmployeeSystem/api/logout";
</script>

</body>
</html>
