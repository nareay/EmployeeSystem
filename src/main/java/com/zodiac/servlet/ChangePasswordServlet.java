package com.zodiac.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import com.zodiac.util.DBConfig;
import javax.servlet.http.HttpSession;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.*;

/**
 * ChangePasswordServlet
 *
 * This servlet allows a logged-in user to update their password.
 * It checks the old password, validates the new one, and updates it in the DB.
 * Returns a JSON response instead of plain text.
 */
public class ChangePasswordServlet extends HttpServlet {

    /**
     * Utility method to build a simple JSON response manually.
     * (No external libraries like Gson required.)
     */
    private String toJson(String status, String message) {
        return "{ \"status\": \"" + status + "\", \"message\": \"" + message + "\" }";
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Response type is JSON
        resp.setContentType("application/json;charset=UTF-8");


        // --- 🔑 API key check ---
        String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals("APIKEY123456789")) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write(toJson("error", "Invalid API key"));
            return;
        }


               // Get logged-in employee ID from session
        //String empNo = session.getAttribute("emp_no").toString();


        // --- 2. Read request parameters from form ---below 3 lines replaced by next 5 line for JSON format
        //String oldPassword = req.getParameter("oldPassword");
        //String newPassword = req.getParameter("newPassword");
        //String confirmPassword = req.getParameter("confirmPassword");


        ObjectMapper mapper = new ObjectMapper();
        Map<String,String> payload = mapper.readValue(req.getReader(), Map.class);
        String empNo = payload.get("emp_no");
        String oldPassword = payload.get("oldPassword");
        String newPassword = payload.get("newPassword");
        String confirmPassword = payload.get("confirmPassword");


        // If emp_no not in JSON, fallback to session ---
        if (empNo == null || empNo.isEmpty()) {
            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("emp_no") == null) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.getWriter().write(toJson("error", "Please login first"));
                return;
            }
            empNo = session.getAttribute("emp_no").toString();
        }


        // Validate parameters
        if (oldPassword == null || newPassword == null || confirmPassword == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST); // 400
            resp.getWriter().write(toJson("error", "Missing parameters"));
            return;
        }

        // New password and confirmation must match
        if (!newPassword.equals(confirmPassword)) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(toJson("error", "Passwords do not match"));
            return;
        }

        // --- 3. SQL queries ---
        String sqlCheck = "SELECT password FROM login WHERE id=?"; // to validate old password
        String sqlUpdate = "UPDATE login SET password=? WHERE id=?"; // to update new password

        try (
                Connection con = DBConfig.getConnection();              // get DB connection
                PreparedStatement psCheck = con.prepareStatement(sqlCheck);
                PreparedStatement psUpdate = con.prepareStatement(sqlUpdate)
        ) {
            // --- 4. Check if old password matches DB ---
            psCheck.setString(1, empNo);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next() && rs.getString("password").equals(oldPassword)) {
                    // Old password matched → Update new password
                    psUpdate.setString(1, newPassword);
                    psUpdate.setString(2, empNo);

                    int rows = psUpdate.executeUpdate();
                    if (rows > 0) {
                        // Success
                        resp.setStatus(HttpServletResponse.SC_OK); // 200
                        resp.getWriter().write(toJson("success", "Password updated successfully"));
                    } else {
                        // Update failed for some reason
                        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR); // 500
                        resp.getWriter().write(toJson("error", "Failed to update password"));
                    }
                } else {
                    // Old password incorrect
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    resp.getWriter().write(toJson("error", "Old password incorrect"));
                }
            }
        } catch (Exception e) {
            // --- 5. Handle DB/Server errors ---
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(toJson("error", "Server error"));
        }
    }
}
