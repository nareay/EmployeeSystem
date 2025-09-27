package com.zodiac.servlet;

import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;

public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Get the existing session, don't create a new one
        HttpSession session = req.getSession(false);

        // If session exists, invalidate it (removes all attributes and logs the user out)
        if (session != null) {
            session.invalidate();
        }

        // Check if the request was made via AJAX
        String requestedWith = req.getHeader("X-Requested-With");

        if ("XMLHttpRequest".equals(requestedWith)) {
            // AJAX request → return JSON response
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write("{\"success\": true, \"message\": \"Logged out successfully\"}");
        } else {
            // Normal browser request → redirect to login page
            resp.sendRedirect(req.getContextPath() + "/index.html");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Some apps prefer POST for logout. We’ll just reuse doGet logic.
        doGet(req, resp);
    }
}

