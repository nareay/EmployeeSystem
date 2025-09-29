package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;

public class ChangePasswordServlet extends HttpServlet {

    private static final String API_KEY = "APIKEY123456789";

    /**
     * Utility method to build a simple JSON response manually
     */
    private String toJson(String status, String message) {
        return "{ \"status\": \"" + status + "\", \"message\": \"" + message + "\" }";
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        // --- 1. API Key check ---
        String apiKey = req.getHeader("X-API-KEY");
        if (apiKey == null || !apiKey.equals(API_KEY)) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().write(toJson("error", "Invalid API key"));
            return;
        }

        // --- 2. Parse JSON body ---
        ObjectMapper mapper = new ObjectMapper();
        Map<String, String> payload;
        try {
            payload = mapper.readValue(req.getReader(), Map.class);
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(toJson("error", "Invalid JSON format"));
            return;
        }

        String empNo = payload.get("emp_no");
        String oldPassword = payload.get("oldPassword");
        String newPassword = payload.get("newPassword");
        String confirmPassword = payload.get("confirmPassword");

        // --- 3. If emp_no is not in JSON, get from session ---
        if (empNo == null || empNo.isEmpty()) {
            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("emp_no") == null) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                resp.getWriter().write(toJson("error", "Please login first"));
                return;
            }
            empNo = session.getAttribute("emp_no").toString();
        }

        // --- 4. Validate parameters ---
        if (oldPassword == null || newPassword == null || confirmPassword == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(toJson("error", "Missing parameters"));
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(toJson("error", "Passwords do not match"));
            return;
        }

        // --- 5. SQL: Check old password and update ---
        String sqlCheck = "SELECT password FROM login WHERE id=?";
        String sqlUpdate = "UPDATE login SET password=? WHERE id=?";

        try (Connection con = DBConfig.getConnection();
             PreparedStatement psCheck = con.prepareStatement(sqlCheck);
             PreparedStatement psUpdate = con.prepareStatement(sqlUpdate)) {

            psCheck.setString(1, empNo);
            try (ResultSet rs = psCheck.executeQuery()) {
                if (rs.next() && rs.getString("password").equals(oldPassword)) {
                    // Old password correct → update
                    psUpdate.setString(1, newPassword);
                    psUpdate.setString(2, empNo);

                    int rows = psUpdate.executeUpdate();
                    if (rows > 0) {
                        resp.setStatus(HttpServletResponse.SC_OK);
                        resp.getWriter().write(toJson("success", "Password updated successfully"));
                    } else {
                        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                        resp.getWriter().write(toJson("error", "Failed to update password"));
                    }
                } else {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    resp.getWriter().write(toJson("error", "Old password incorrect"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write(toJson("error", "Server error"));
        }
    }
}
