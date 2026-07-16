package com.a2v.server.excel;

import cn.afterturn.easypoi.excel.export.styler.AbstractExcelExportStyler;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;

/**
 * A2V 导出样式：现代简约风，微软雅黑字体，蓝白色调
 */
public class A2VExportStyler extends AbstractExcelExportStyler {

    private static final byte[] TITLE_BG   = { 0x1E, 0x3A, 0x5F };
    private static final byte[] HEADER_BG  = { 0x3B, 0x7B, (byte) 0xA8 };
    private static final byte[] BORDER_CLR = { (byte) 0xC0, (byte) 0xC7, (byte) 0xD0 };
    private static final byte[] FONT_DARK  = { 0x33, 0x33, 0x33 };
    private static final byte[] WHITE_RGB  = { (byte) 0xFF, (byte) 0xFF, (byte) 0xFF };

    private static final String FONT_NAME = "微软雅黑";

    private final XSSFWorkbook xssfWb;

    public A2VExportStyler(Workbook workbook) {
        this.xssfWb = (XSSFWorkbook) workbook;
        super.createStyles(workbook);
    }

    /** 大标题：靛蓝底 + 白色 16pt 微软雅黑加粗 */
    @Override
    public CellStyle getTitleStyle(short color) {
        XSSFCellStyle style = xssfWb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(TITLE_BG, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFFont font = xssfWb.createFont();
        font.setFontName(FONT_NAME);
        font.setBold(true);
        font.setFontHeightInPoints((short) 18);
        font.setColor(new XSSFColor(WHITE_RGB, null));
        style.setFont(font);
        return style;
    }

    /** 表头：湖蓝底 + 白色 10pt 微软雅黑 */
    @Override
    public CellStyle getHeaderStyle(short color) {
        XSSFCellStyle style = xssfWb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(HEADER_BG, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorder(style, BorderStyle.THIN);

        XSSFFont font = xssfWb.createFont();
        font.setFontName(FONT_NAME);
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setColor(new XSSFColor(WHITE_RGB, null));
        style.setFont(font);
        return style;
    }

    /** 数据正文：微软雅黑 11pt 深灰字 */
    @Override
    public CellStyle stringSeptailStyle(Workbook workbook, boolean isWarp) {
        XSSFCellStyle style = xssfWb.createCellStyle();
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        setBorder(style, BorderStyle.THIN);

        XSSFFont font = xssfWb.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints((short) 11);
        font.setColor(new XSSFColor(FONT_DARK, null));
        style.setFont(font);
        return style;
    }

    @Override
    public CellStyle stringNoneStyle(Workbook workbook, boolean isWarp) {
        return stringSeptailStyle(workbook, isWarp);
    }

    private void setBorder(XSSFCellStyle style, BorderStyle bs) {
        XSSFColor bc = new XSSFColor(BORDER_CLR, null);
        style.setBorderTop(bs);    style.setTopBorderColor(bc);
        style.setBorderBottom(bs); style.setBottomBorderColor(bc);
        style.setBorderLeft(bs);   style.setLeftBorderColor(bc);
        style.setBorderRight(bs);  style.setRightBorderColor(bc);
    }
}
