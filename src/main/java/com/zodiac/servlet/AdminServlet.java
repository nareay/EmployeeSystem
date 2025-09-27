package com.zodiac.servlet;
import java.net.URLEncoder;
import com.zodiac.util.DBConfig;
import com.zodiac.util.DBUtilMySQL;
import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.sql.*;

//@WebServlet("/AdminServlet")
public class AdminServlet extends HttpServlet {

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // Always use MySQL
        try (Connection con = DBUtilMySQL.getConnection()) {
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT emp_no, first_name, last_name, designation FROM employee_details");

            resp.setContentType("text/html;charset=UTF-8");
            PrintWriter out = resp.getWriter();

            out.println("<h2>Employees</h2>");
            out.println("<table border='1'>");
            out.println("<tr><th>Emp</th><th>Name</th><th>Designation</th><th>QR</th></tr>");

            while (rs.next()) {
                String emp = rs.getString("emp_no");
                String name = rs.getString("first_name") + " " + rs.getString("last_name");
                String des = rs.getString("designation");

                out.println("<tr>");
                out.println("<td>" + emp + "</td>");
                out.println("<td>" + name + "</td>");
                out.println("<td>" + des + "</td>");
                //out.println("<td><a href='GenerateQR?emp=" + emp + "' target='_blank'>Generate QR</a></td>");
                out.println("<td><a href='GenerateQR?emp=" + emp
                        + "&name=" + URLEncoder.encode(name, "UTF-8")
                        + "&des=" + URLEncoder.encode(des, "UTF-8")
                        + "' target='_blank'>Generate QR</a></td>");
                out.println("</tr>");
            }
            out.println("</table>");
            out.println("<br/>");
            out.println("<a href=\"LogoutServlet\">Logout</a>");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
