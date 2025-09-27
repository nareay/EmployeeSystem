package com.zodiac.servlet;

import com.zodiac.util.DBConfig;

import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.*;

public class LoginServlet extends HttpServlet {

    //@Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Ensure UTF-8 encoding
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("text/html;charset=UTF-8");

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        String sql = "SELECT id AS emp_no, role FROM login WHERE email=? AND password=?";

        try (Connection con = DBConfig.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);
            ps.setString(2, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String empNo = rs.getString("emp_no");
                    String role = rs.getString("role");

                    // Store in session
                    HttpSession session = req.getSession();
                    session.setAttribute("emp_no", empNo);
                    session.setAttribute("role", role);
                    //session.setAttribute("emp_no", rs.getString("id"));

                    // Use context path for proper redirects
                    String contextPath = req.getContextPath();
                    if ("admin".equalsIgnoreCase(role)) {
                        resp.sendRedirect(contextPath + "/admin.html");
                    } else {
                        resp.sendRedirect(contextPath + "/details.jsp");
                    }
                } else {
                    // Invalid credentials
                    String contextPath = req.getContextPath();
                    resp.sendRedirect(contextPath + "/index.html?error=Invalid+credentials");
                }
            }

        } catch (Exception e) {
            e.printStackTrace(); // Log the exception
            // Redirect to login with server error
            String contextPath = req.getContextPath();
            resp.sendRedirect(contextPath + "/index.html?error=Server+error");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Redirect GET requests to login page
        resp.sendRedirect(req.getContextPath() + "/index.html");
    }
}
