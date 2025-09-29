package com.zodiac.servlet;

import com.zodiac.util.DBConfig;
import org.json.JSONArray;
import org.json.JSONObject;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;

@WebServlet("/api/dummy-report/*")
public class DummyServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        PrintWriter out = resp.getWriter();

        String pathInfo = req.getPathInfo(); // expected "/{emp_no}"
        // --- 1. Validate emp_no in path ---
        if (pathInfo == null || pathInfo.length() <= 1) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Employee number required in URL (use /attendance-report/{emp_no})\"}");
            System.out.println("[AttendanceReport] missing emp_no in pathInfo: " + pathInfo);
            return;
        }

        final int empNo;
        try {
            empNo = Integer.parseInt(pathInfo.substring(1).trim());
        } catch (NumberFormatException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Invalid employee number in URL\"}");
            System.out.println("[AttendanceReport] invalid empNo in path: " + pathInfo);
            return;
        }

        // --- 2. Read month & year query params ---
        String monthStr = req.getParameter("month");
        String yearStr  = req.getParameter("year");
        if (monthStr == null || yearStr == null || monthStr.isBlank() || yearStr.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Missing month or year parameter (use ?month=M&year=YYYY)\"}");
            System.out.println("[AttendanceReport] missing month/year: month=" + monthStr + " year=" + yearStr);
            return;
        }

        int month, year;
        try {
            month = Integer.parseInt(monthStr);
            year  = Integer.parseInt(yearStr);
        } catch (NumberFormatException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"Month and Year must be integers\"}");
            System.out.println("[AttendanceReport] month/year parse error: month=" + monthStr + " year=" + yearStr);
            return;
        }

        // Debug log - very useful in catalina.out
        System.out.println("[AttendanceReport] request -> empNo=" + empNo + " month=" + month + " year=" + year);

        JSONArray arr = new JSONArray();

        String sql = "SELECT attendance_date, in_time, out_time, total_hours " +
                "FROM attendance " +
                "WHERE emp_no = ? AND MONTH(attendance_date) = ? AND YEAR(attendance_date) = ? " +
                "ORDER BY attendance_date";

        try (Connection conn = DBConfig.getConnection()) {
            // debug the DB/catalog used by this connection
            try {
                String catalog = (conn != null) ? conn.getCatalog() : null;
                System.out.println("[AttendanceReport] DB catalog/schema: " + catalog);
            } catch (Exception ignore) {}

            if (conn == null) {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.write("{\"error\":\"Database connection failed\"}");
                System.out.println("[AttendanceReport] DB connection is null");
                return;
            }

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, empNo);          // emp_no
                ps.setInt(2, month);          // MONTH(...)
                ps.setInt(3, year);           // YEAR(...)

                // debug the params (can't print full prepared statement easily across JDBC vendors)
                System.out.println("[AttendanceReport] Executing query with params: empNo=" + empNo + " month=" + month + " year=" + year);

                try (ResultSet rs = ps.executeQuery()) {
                    boolean any = false;
                    while (rs.next()) {
                        any = true;
                        JSONObject obj = new JSONObject();
                        Date attDate = rs.getDate("attendance_date");
                        obj.put("attendance_date", attDate != null ? attDate.toString() : "");

                        // Use empty string for null times (never boolean)
                        String inTime = rs.getString("in_time");
                        obj.put("in_time", inTime != null ? inTime : "");

                        String outTime = rs.getString("out_time");
                        obj.put("out_time", outTime != null ? outTime : "");

                        // total_hours => numeric, default 0.0
                        Object th = rs.getObject("total_hours");
                        double totalHours = 0.0;
                        if (th != null) {
                            try { totalHours = rs.getDouble("total_hours"); }
                            catch (Exception ex) { totalHours = 0.0; }
                        }
                        obj.put("total_hours", totalHours);

                        arr.put(obj);
                    }
                    if (!any) {
                        System.out.println("[AttendanceReport] query returned 0 rows for empNo=" + empNo);
                    } else {
                        System.out.println("[AttendanceReport] query returned " + arr.length() + " rows");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.write("{\"error\":\"" + e.getMessage() + "\"}");
            return;
        }

        // --- final response (array; empty array means no records) ---
        out.write(arr.toString());
    }
}
