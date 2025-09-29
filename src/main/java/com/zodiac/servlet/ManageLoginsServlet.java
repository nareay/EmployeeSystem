package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.*;

public class ManageLoginsServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/html;charset=UTF-8");
        req.setCharacterEncoding("UTF-8");

        // ✅ Session-based admin check
        HttpSession session = req.getSession(false);
        if (session == null || !"admin".equals(session.getAttribute("role"))) {
            resp.getWriter().write("<p style='color:red'>Unauthorized access. Only Admin allowed.</p>");
            return;
        }

        String action = req.getParameter("action");
        if (action == null || action.isBlank()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing action parameter");
            return;
        }

        try (Connection con = DBConfig.getConnection()) {
            if (con == null) {
                resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database connection failed");
                return;
            }

            if ("delete".equalsIgnoreCase(action)) {
                handleDelete(req, con);
            } else if ("save".equalsIgnoreCase(action)) {
                handleSave(req, con);
            } else {
                resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid action: " + action);
                return;
            }

        } catch (Exception e) {
            e.printStackTrace();
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error: " + e.getMessage());
            return;
        }

        // ✅ Always go back to JSP
        resp.sendRedirect(req.getContextPath() + "/managelogins.jsp");
    }

    private void handleDelete(HttpServletRequest req, Connection con) throws SQLException {
        String idStr = req.getParameter("id");
        if (idStr == null || idStr.isBlank()) return;

        int id = Integer.parseInt(idStr);
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM login WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void handleSave(HttpServletRequest req, Connection con) throws SQLException {
        String idStr = req.getParameter("id");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String role = req.getParameter("role");

        if (email == null || password == null || role == null ||
                email.isBlank() || password.isBlank() || role.isBlank()) {
            return;
        }

        if (idStr == null || idStr.isBlank()) {
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO login (email, password, role) VALUES (?, ?, ?)")) {
                ps.setString(1, email);
                ps.setString(2, password);
                ps.setString(3, role);
                ps.executeUpdate();
            }
        } else {
            int id = Integer.parseInt(idStr);
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE login SET email=?, password=?, role=? WHERE id=?")) {
                ps.setString(1, email);
                ps.setString(2, password);
                ps.setString(3, role);
                ps.setInt(4, id);
                ps.executeUpdate();
            }
        }
    }
}
