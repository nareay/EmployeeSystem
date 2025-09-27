package com.zodiac.servlet;

import com.zodiac.util.DBUtilMySQL;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.sql.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.databind.ObjectMapper;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.*;
import java.util.Map;


@WebServlet("/api/attendance") // So no need of mapping in web xml
public class EditAttendanceServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String date = req.getParameter("date"); // yyyy-MM-dd
        if (date == null || date.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"date parameter required\"}");
            return;
        }

        resp.setContentType("application/json;charset=UTF-8");
        JSONArray arr = new JSONArray();

        String sql = "SELECT e.emp_no, e.first_name, e.last_name, " +
                "IFNULL(a.in_time, '00:00:00') AS in_time, " +
                "IFNULL(a.out_time, '00:00:00') AS out_time, " +
                "IFNULL(a.total_hours, 0) AS total_hours, " +
                "? AS attendance_date " +
                "FROM employee_details e " +
                "LEFT JOIN attendance a ON e.emp_no = a.emp_no AND a.attendance_date = ? " +
                "ORDER BY e.emp_no";

        try (Connection con = DBUtilMySQL.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, date); // for attendance_date alias
            ps.setString(2, date); // for join condition
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                JSONObject obj = new JSONObject();
                obj.put("emp_no", rs.getInt("emp_no"));
                obj.put("first_name", rs.getString("first_name"));
                obj.put("last_name", rs.getString("last_name"));
                obj.put("in_time", rs.getString("in_time"));
                obj.put("out_time", rs.getString("out_time"));
                obj.put("total_hours", rs.getDouble("total_hours"));
                obj.put("attendance_date", rs.getString("attendance_date"));
                arr.put(obj);
            }

        } catch (Exception e) {
            throw new ServletException(e);
        }

        try (PrintWriter out = resp.getWriter()) {
            out.print(arr.toString());
        }
    }

    /**
     * Handles updating (or inserting) attendance for an employee on a given date.
     * Called when your frontend sends a PUT request to /api/attendance
     * with JSON body like:
     * {
     *   "emp_no": 101,
     *   "attendance_date": "2025-09-12",
     *   "in_time": "09:30",
     *   "out_time": "18:15",
     *   "total_hours": 8.75
     * }
     */
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        try {
            JSONObject json = new JSONObject(new BufferedReader(req.getReader()).lines().reduce("", (a,b) -> a+b));

            int empNo = json.getInt("emp_no");
            String attendanceDate = json.getString("attendance_date"); // expect yyyy-MM-dd
            String inTime = json.optString("in_time", null);
            String outTime = json.optString("out_time", null);
            double totalHours = json.optDouble("total_hours", 0);

            try (Connection con = DBUtilMySQL.getConnection()) {
                String checkSql = "SELECT id FROM attendance WHERE emp_no=? AND attendance_date=?";
                try (PreparedStatement checkPs = con.prepareStatement(checkSql)) {
                    checkPs.setInt(1, empNo);
                    checkPs.setString(2, attendanceDate);
                    ResultSet rs = checkPs.executeQuery();

                    if (rs.next()) {
                        String updateSql = "UPDATE attendance SET in_time=?, out_time=?, total_hours=? WHERE emp_no=? AND attendance_date=?";
                        try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                            ps.setString(1, inTime);
                            ps.setString(2, outTime);
                            ps.setDouble(3, totalHours);
                            ps.setInt(4, empNo);
                            ps.setString(5, attendanceDate);
                            ps.executeUpdate();
                        }
                    } else {
                        String insertSql = "INSERT INTO attendance (emp_no, attendance_date, in_time, out_time, total_hours) VALUES (?,?,?,?,?)";
                        try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                            ps.setInt(1, empNo);
                            ps.setString(2, attendanceDate);
                            ps.setString(3, inTime);
                            ps.setString(4, outTime);
                            ps.setDouble(5, totalHours);
                            ps.executeUpdate();
                        }
                    }
                }
            }

            resp.getWriter().write("{\"message\":\"Attendance saved successfully\"}");

        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }




}
