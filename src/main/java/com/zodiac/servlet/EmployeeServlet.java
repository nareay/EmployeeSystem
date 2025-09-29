package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.*;
import java.sql.*;
import java.util.*;

public class EmployeeServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();

    // 🔑 Define your API key (same as auth.js)
    //private static final String API_KEY = "APIKEY123456789"; //CORSFilter.java implemented

    // 🔐 Common check before each request
    private boolean isAuthorized(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        //CORSFilter.java implemented
        /*String key = req.getHeader("X-API-KEY");
        if (key == null || !API_KEY.equals(key)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", "Forbidden: Invalid API key"));
            return false;
        } */
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");

        // ✅ Block if API key invalid
        if (!isAuthorized(req, resp)) return;

        String path = req.getPathInfo(); // /{id} or null
        try (Connection con = DBConfig.getConnection()) {
            if (path == null || path.equals("/")) {
                // GET all employees
                List<Map<String, Object>> employees = new ArrayList<>();
                try (Statement stmt = con.createStatement()) {
                    ResultSet rs = stmt.executeQuery("SELECT * FROM employee_details");
                    while (rs.next()) {
                        employees.add(extractEmployee(rs));
                    }
                }
                mapper.writeValue(resp.getOutputStream(), employees);
            } else {
                // GET single employee by ID
                String empIdStr = path.substring(1); // remove leading '/'
                int empId = Integer.parseInt(empIdStr);
                String sql = "SELECT * FROM employee_details WHERE emp_no=?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, empId);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        mapper.writeValue(resp.getOutputStream(), extractEmployee(rs));
                    } else {
                        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        mapper.writeValue(resp.getOutputStream(), Map.of("error", "Employee not found"));
                    }
                }
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", e.getMessage()));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");

        // ✅ Block if API key invalid
        if (!isAuthorized(req, resp)) return;

        try {
            Map<String, Object> payload = mapper.readValue(req.getReader(), Map.class);
            try (Connection con = DBConfig.getConnection()) {
                String sql = "INSERT INTO employee_details(first_name,last_name,gender,permanent_address,temporary_address,aadhar_no,skillset,designation,salary_per_hour,emp_phone,comments) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, (String) payload.get("first_name"));
                    ps.setString(2, (String) payload.get("last_name"));
                    ps.setString(3, (String) payload.get("gender"));
                    ps.setString(4, (String) payload.get("permanent_address"));
                    ps.setString(5, (String) payload.get("temporary_address"));
                    ps.setString(6, (String) payload.get("aadhar_no"));
                    ps.setString(7, (String) payload.get("skillset"));
                    ps.setString(8, (String) payload.get("designation"));
                    ps.setDouble(9, parseDouble(payload.get("salary_per_hour")));
                    ps.setString(10, (String) payload.get("emp_phone"));
                    ps.setString(11, (String) payload.get("comments"));
                    ps.executeUpdate();

                    ResultSet keys = ps.getGeneratedKeys();
                    int empId = keys.next() ? keys.getInt(1) : 0;
                    mapper.writeValue(resp.getOutputStream(), Map.of("message","Employee created","emp_no", empId));
                }
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", e.getMessage()));
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");

        // ✅ Block if API key invalid
        if (!isAuthorized(req, resp)) return;

        String path = req.getPathInfo(); // /{id}
        if (path == null || path.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            mapper.writeValue(resp.getOutputStream(), Map.of("error","Employee ID required in URL"));
            return;
        }

        int empId = Integer.parseInt(path.substring(1));
        try {
            Map<String, Object> payload = mapper.readValue(req.getReader(), Map.class);
            try (Connection con = DBConfig.getConnection()) {
                String sql = "UPDATE employee_details SET first_name=?,last_name=?,gender=?,permanent_address=?,temporary_address=?,aadhar_no=?,skillset=?,designation=?,salary_per_hour=?,emp_phone=?,comments=? WHERE emp_no=?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, (String) payload.get("first_name"));
                    ps.setString(2, (String) payload.get("last_name"));
                    ps.setString(3, (String) payload.get("gender"));
                    ps.setString(4, (String) payload.get("permanent_address"));
                    ps.setString(5, (String) payload.get("temporary_address"));
                    ps.setString(6, (String) payload.get("aadhar_no"));
                    ps.setString(7, (String) payload.get("skillset"));
                    ps.setString(8, (String) payload.get("designation"));
                    ps.setDouble(9, parseDouble(payload.get("salary_per_hour")));
                    ps.setString(10, (String) payload.get("emp_phone"));
                    ps.setString(11, (String) payload.get("comments"));
                    ps.setInt(12, empId);

                    int updated = ps.executeUpdate();
                    if (updated > 0) {
                        mapper.writeValue(resp.getOutputStream(), Map.of("message","Employee updated"));
                    } else {
                        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        mapper.writeValue(resp.getOutputStream(), Map.of("error","Employee not found"));
                    }
                }
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", e.getMessage()));
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");

        if (!isAuthorized(req, resp)) return;

        String path = req.getPathInfo(); // e.g. "/13"
        if (path == null || path.equals("/")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", "Employee ID required in URL"));
            return;
        }

        String idStr = path.replace("/", "").trim();
        int empId;
        try {
            empId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", "Invalid employee ID"));
            return;
        }

        try (Connection con = DBConfig.getConnection()) {
            if (con == null) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                mapper.writeValue(resp.getOutputStream(), Map.of("error", "Database connection failed"));
                return;
            }

            String sql = "DELETE FROM employee_details WHERE emp_no = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, empId);
                int deleted = ps.executeUpdate();
                if (deleted > 0) {
                    resp.setStatus(HttpServletResponse.SC_OK);
                    mapper.writeValue(resp.getOutputStream(), Map.of("message", "Employee deleted successfully"));
                } else {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    mapper.writeValue(resp.getOutputStream(), Map.of("error", "Employee not found"));
                }
            }
        } catch (SQLException e) {
            String msg = e.getMessage();
            if (msg != null && msg.contains("foreign key constraint")) {
                resp.setStatus(HttpServletResponse.SC_CONFLICT);
                mapper.writeValue(resp.getOutputStream(), Map.of("error", "Cannot delete employee because attendance or related records exist"));
            } else {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                mapper.writeValue(resp.getOutputStream(), Map.of("error", "SQL Exception: " + msg));
            }
            e.printStackTrace();
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            mapper.writeValue(resp.getOutputStream(), Map.of("error", "Exception: " + e.getMessage()));
            e.printStackTrace();
        }
    }


    // Helper: extract employee record into Map
    private Map<String,Object> extractEmployee(ResultSet rs) throws SQLException {
        Map<String,Object> emp = new HashMap<>();
        emp.put("emp_no", rs.getInt("emp_no"));
        emp.put("first_name", rs.getString("first_name"));
        emp.put("last_name", rs.getString("last_name"));
        emp.put("gender", rs.getString("gender"));
        emp.put("permanent_address", rs.getString("permanent_address"));
        emp.put("temporary_address", rs.getString("temporary_address"));
        emp.put("aadhar_no", rs.getString("aadhar_no"));
        emp.put("skillset", rs.getString("skillset"));
        emp.put("designation", rs.getString("designation"));
        emp.put("salary_per_hour", rs.getDouble("salary_per_hour"));
        emp.put("emp_phone", rs.getString("emp_phone"));
        emp.put("comments", rs.getString("comments"));
        return emp;
    }

    private double parseDouble(Object value) {
        if (value == null) return 0;
        if (value instanceof Number) return ((Number) value).doubleValue();
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
