package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.util.*;

public class LoginServletAPI extends HttpServlet {

  //private static final String VALID_API_KEY = "APIKEY123456789"; //CORSFilter.java implemented

  // In-memory token store
  private static final Map<String, Long> tokenStore = new HashMap<>();
  private static final long TOKEN_VALIDITY = 30 * 60 * 1000; // 30 min

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse resp)
          throws ServletException, IOException {

    resp.setContentType("application/json;charset=UTF-8");
    req.setCharacterEncoding("UTF-8");
    PrintWriter out = resp.getWriter();

    try {

      // 1. Validate API key - //CORSFilter.java implemented
      /*
      String apiKey = req.getHeader("X-API-KEY");
      if (apiKey == null || !VALID_API_KEY.equals(apiKey)) {
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        out.print("{\"error\":\"Invalid API key\"}");
        return;
      }
      */

      // 2. Read credentials
      String email = req.getParameter("email");
      String password = req.getParameter("password");

      if (email == null || password == null) {
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        out.print("{\"error\":\"Missing email or password\"}");
        return;
      }

      // 3. Validate against DB (replace with your DB)
      String sql = "SELECT id AS emp_no, role FROM login WHERE email=? AND password=?";
      try (Connection con = DBConfig.getConnection();
           PreparedStatement ps = con.prepareStatement(sql)) {

        ps.setString(1, email);
        ps.setString(2, password);

        try (ResultSet rs = ps.executeQuery()) {
          if (rs.next()) {
            String empNo = rs.getString("emp_no");
            String role = rs.getString("role");

            // 4. Generate token
            String token = UUID.randomUUID().toString();
            tokenStore.put(token, System.currentTimeMillis() + TOKEN_VALIDITY);

            // 5. Create server session
            HttpSession session = req.getSession(true);
            session.setAttribute("emp_no", empNo);
            session.setAttribute("role", role);
            session.setAttribute("token", token);
            session.setMaxInactiveInterval(30 * 60); // 30 min

            // 6. Return JSON
            resp.setStatus(HttpServletResponse.SC_OK);
            out.print("{\"status\":\"success\",\"emp_no\":\"" + empNo + "\",\"role\":\"" + role
                    + "\",\"token\":\"" + token + "\",\"expires_in\":1800}");
          } else {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.print("{\"status\":\"error\",\"error\":\"Invalid credentials\"}");
          }
        }
      }

    } catch (Exception e) {
      e.printStackTrace();
      resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
      out.print("{\"error\":\"Server error occurred\"}");
    } finally {
      out.close();
    }
  }

  // Check token validity (optional)
  public static boolean isValidToken(String token) {
    if (token == null) return false;
    Long expiry = tokenStore.get(token);
    if (expiry == null) return false;
    if (System.currentTimeMillis() > expiry) {
      tokenStore.remove(token);
      return false;
    }
    return true;
  }
}
