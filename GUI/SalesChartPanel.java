package GUI;

import java.awt.*;
import javax.swing.*;

public class SalesChartPanel extends JPanel {
    private long[] data = new long[0];
    private int highlightL = -1;
    private int highlightR = -1;
    private int editedIndex = -1;

    public SalesChartPanel() {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 218, 226)),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
    }

    public void updateChart(long[] data, int l, int r, int editedIndex) {
        this.data = data;
        this.highlightL = l;
        this.highlightR = r;
        this.editedIndex = editedIndex;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (data == null || data.length <= 1) return;

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int n = data.length - 1;
        int w = getWidth();
        int h = getHeight();
        int padLeft = 55, padRight = 25, padTop = 30, padBottom = 35;
        int plotW = w - padLeft - padRight;
        int plotH = h - padTop - padBottom;

        if (plotW <= 0 || plotH <= 0) return;

        // Xác định cửa sổ hiển thị nếu N quá lớn (tối đa 120 điểm quanh vùng chọn để dễ nhìn)
        int viewStart = 1;
        int viewEnd = n;
        if (n > 120) {
            int center = (highlightL >= 1 && highlightR >= highlightL) ? (highlightL + highlightR) / 2 : 1;
            viewStart = Math.max(1, center - 60);
            viewEnd = Math.min(n, viewStart + 119);
            if (viewEnd - viewStart < 119) {
                viewStart = Math.max(1, viewEnd - 119);
            }
        }

        int count = viewEnd - viewStart + 1;
        long maxVal = 1;
        for (int i = viewStart; i <= viewEnd; i++) {
            if (data[i] > maxVal) maxVal = data[i];
        }

        // Vẽ tiêu đề biểu đồ
        g2.setColor(new Color(30, 41, 59));
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        String title = "Daily Sales Timeline (Showing Days " + viewStart + " to " + viewEnd + " of " + n + ")";
        g2.drawString(title, padLeft, 18);

        // Vẽ vùng highlight [highlightL, highlightR]
        int visL = Math.max(viewStart, highlightL);
        int visR = Math.min(viewEnd, highlightR);
        if (visL <= visR && highlightL >= 1) {
            int x1 = padLeft + (int) ((visL - viewStart) * (double) plotW / Math.max(1, count - 1));
            int x2 = padLeft + (int) ((visR - viewStart) * (double) plotW / Math.max(1, count - 1));
            if (count == 1) { x1 = padLeft; x2 = padLeft + plotW; }
            int boxX = Math.max(padLeft, x1 - 6);
            int boxW = Math.min(padLeft + plotW - boxX, (x2 - x1) + 12);

            g2.setColor(new Color(13, 148, 136, 35));
            g2.fillRect(boxX, padTop, Math.max(4, boxW), plotH);
            g2.setColor(new Color(13, 148, 136, 120));
            g2.drawRect(boxX, padTop, Math.max(4, boxW), plotH);
        }

        // Vẽ lưới ngang và trục Y
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        for (int step = 0; step <= 4; step++) {
            int y = padTop + plotH - (step * plotH / 4);
            long val = (maxVal * step) / 4;
            g2.setColor(new Color(235, 240, 245));
            g2.drawLine(padLeft, y, padLeft + plotW, y);
            g2.setColor(new Color(100, 116, 139));
            g2.drawString(String.valueOf(val), 8, y + 4);
        }

        // Vẽ trục tọa độ
        g2.setColor(new Color(148, 163, 184));
        g2.drawLine(padLeft, padTop, padLeft, padTop + plotH);
        g2.drawLine(padLeft, padTop + plotH, padLeft + plotW, padTop + plotH);

        // Vẽ đường nối và các điểm dữ liệu
        int prevX = -1, prevY = -1;
        for (int i = viewStart; i <= viewEnd; i++) {
            int idx = i - viewStart;
            int x = (count == 1) ? padLeft + plotW / 2 : padLeft + (int) (idx * (double) plotW / (count - 1));
            int y = padTop + plotH - (int) ((data[i] / (double) maxVal) * (plotH - 10));

            if (prevX != -1) {
                g2.setColor(new Color(15, 118, 110));
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(prevX, prevY, x, y);
            }

            boolean inRange = (i >= highlightL && i <= highlightR);
            boolean isEdited = (i == editedIndex);

            if (isEdited) {
                g2.setColor(new Color(234, 88, 12));
                g2.fillOval(x - 5, y - 5, 10, 10);
            } else if (inRange) {
                g2.setColor(new Color(13, 148, 136));
                g2.fillOval(x - 4, y - 4, 8, 8);
            } else if (count <= 60) {
                g2.setColor(new Color(100, 116, 139));
                g2.fillOval(x - 3, y - 3, 6, 6);
            }

            // Hiển thị nhãn giá trị nếu số điểm ít
            if (count <= 25) {
                g2.setColor(new Color(51, 65, 85));
                g2.drawString(String.valueOf(data[i]), x - 8, y - 8);
                g2.drawString("D" + i, x - 8, padTop + plotH + 16);
            } else if (idx % Math.max(1, count / 10) == 0) {
                g2.setColor(new Color(100, 116, 139));
                g2.drawString("D" + i, x - 10, padTop + plotH + 16);
            }

            prevX = x;
            prevY = y;
        }
    }
}