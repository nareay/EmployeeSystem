package com.zodiac.servlet;

import com.zodiac.util.DBConfig;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.*;

@WebServlet("/AttendanceServlet1")
public class AttendanceServlet1 extends HttpServlet {

    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String emp = req.getParameter("emp_no");
        String date = req.getParameter("attendance_date");
        String inTime = req.getParameter("in_time");
        String outTime = req.getParameter("out_time");
        String total = req.getParameter("total_hours");

        String sql = "INSERT INTO attendance(emp_no, attendance_date, in_time, out_time, total_hours) VALUES (?, ?, ?, ?, ?)";

        try (Connection con = DBConfig.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, emp);
            ps.setDate(2, java.sql.Date.valueOf(date));
            ps.setString(3, inTime);
            ps.setString(4, outTime);
            ps.setDouble(5, Double.parseDouble(total == null || total.isEmpty() ? "0" : total));

            ps.executeUpdate();

            resp.sendRedirect("attendance.html");

        } catch (SQLIntegrityConstraintViolationException ex) {
            resp.getWriter().println("Attendance for this employee on this date already exists.");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
