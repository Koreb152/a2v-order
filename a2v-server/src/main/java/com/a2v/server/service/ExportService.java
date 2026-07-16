package com.a2v.server.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public interface ExportService {

    /**
     * 导出全部订单台账
     */
    void exportOrders(OutputStream os) throws IOException;

    /**
     * 导出单个订单的跟单明细
     */
    void exportOrderDetail(OutputStream os, String orderId) throws IOException;

    /**
     * 从 Excel 导入订单台账（含自动生成跟单明细）
     */
    int importOrders(InputStream inputStream) throws Exception;
}
