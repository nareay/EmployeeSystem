package com.zodiac.servlet;

import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.net.URLEncoder;

//@WebServlet("/GenerateQR")
public class GenerateQR extends HttpServlet {

    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String emp = req.getParameter("emp");
        if (emp == null || emp.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing emp parameter");
            return;
        }

        // Optional: Include more info
        // String name = req.getParameter("name");
        // String des = req.getParameter("des");
        // String qrData = "Emp No: " + emp + "\nName: " + name + "\nDesignation: " + des;
        String qrData = emp;

        int size = 250;
        String sizeParam = req.getParameter("size");
        if (sizeParam != null) {
            try { size = Integer.parseInt(sizeParam); } catch (NumberFormatException ignored) {}
        }

        resp.setContentType("image/png");
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        try {
            BitMatrix matrix = new MultiFormatWriter().encode(URLEncoder.encode(qrData, "UTF-8"),
                    BarcodeFormat.QR_CODE, size, size);
            MatrixToImageWriter.writeToStream(matrix, "PNG", resp.getOutputStream());
        } catch (WriterException e) {
            throw new ServletException(e);
        }
    }
}
