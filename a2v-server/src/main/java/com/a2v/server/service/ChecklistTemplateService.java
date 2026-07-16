package com.a2v.server.service;

import com.a2v.server.entity.ChecklistTemplate;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface ChecklistTemplateService extends IService<ChecklistTemplate> {

    /**
     * 获取全部清单模板（按 itemNo 升序）
     */
    List<ChecklistTemplate> getAllTemplates();
}
