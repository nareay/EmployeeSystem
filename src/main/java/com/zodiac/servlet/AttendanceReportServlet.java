package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import org.json.JSONArray;
import org.json.JSONObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

@WebServlet("/api/attendance-report/*")
public class AttendanceReportServlet extends HttpServlet {

    private static final String API_KEY = "APIKEY123456789";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();

        // API key check
        String key = req.getHeader("X-API-KEY");
        if (key == null || !API_KEY.equals(key)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            out.write("{\"error\":\"Forbidden: Invalid API key\"}");
            return;
        }

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Employee number required in URL\"}");
            return;
        }

        int empNo;
        try { empNo = Integer.parseInt(pathInfo.substring(1)); }
        catch (NumberFormatException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Invalid employee number\"}");
            return;
        }

        String monthStr = req.getParameter("month");
        String yearStr  = req.getParameter("year");
        if (monthStr == null || yearStr == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Month and year required\"}");
            return;
        }

        int month, year;
        try {
            month = Integer.parseInt(monthStr);
            year  = Integer.parseInt(yearStr);
        } catch (NumberFormatException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Invalid month/year\"}");
            return;
        }

        JSONObject result = new JSONObject();
        JSONArray records = new JSONArray();

        String sqlEmp = "SELECT first_name, last_name, salary_per_hour FROM employee_details WHERE emp_no=?";
        String sqlAtt = "SELECT attendance_date, in_time, out_time, total_hours " +
                "FROM attendance WHERE emp_no=? AND MONTH(attendance_date)=? AND YEAR(attendance_date)=? " +
                "ORDER BY attendance_date";

        try (Connection conn = DBConfig.getConnection()) {
            JSONObject empObj = new JSONObject();
            try (PreparedStatement psEmp = conn.prepareStatement(sqlEmp)) {
                psEmp.setInt(1, empNo);
                try (ResultSet rsEmp = psEmp.executeQuery()) {
                    if (rsEmp.next()) {
                        empObj.put("first_name", rsEmp.getString("first_name"));
                        empObj.put("last_name", rsEmp.getString("last_name"));
                        empObj.put("salary_per_hour", rsEmp.getDouble("salary_per_hour"));
                    }
                }
            }
            result.put("employee", empObj);

            try (PreparedStatement psAtt = conn.prepareStatement(sqlAtt)) {
                psAtt.setInt(1, empNo);
                psAtt.setInt(2, month);
                psAtt.setInt(3, year);

                try (ResultSet rs = psAtt.executeQuery()) {
                    while (rs.next()) {
                        JSONObject rec = new JSONObject();
                        rec.put("attendance_date", rs.getDate("attendance_date") != null ? rs.getDate("attendance_date").toString() : "");
                        rec.put("in_time", rs.getString("in_time") != null ? rs.getString("in_time") : "");
                        rec.put("out_time", rs.getString("out_time") != null ? rs.getString("out_time") : "");
                        rec.put("total_hours", rs.getObject("total_hours") != null ? rs.getDouble("total_hours") : 0);
                        records.put(rec);
                    }
                }
            }

            result.put("records", records);
            out.write(result.toString());

        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"error\":\"" + e.getMessage() + "\"}");
            e.printStackTrace();
        }
    }
}
