package com.a2v.server.service.impl;

import com.a2v.server.entity.ChecklistTemplate;
import com.a2v.server.mapper.ChecklistTemplateMapper;
import com.a2v.server.service.ChecklistTemplateService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 清单模板服务实现
 */
@Service
public class ChecklistTemplateServiceImpl extends ServiceImpl<ChecklistTemplateMapper, ChecklistTemplate>
        implements ChecklistTemplateService {

    /**
     * 获取全部清单模板（按 itemNo 升序）
     */
    @Override
    public List<ChecklistTemplate> getAllTemplates() {
        return list(new LambdaQueryWrapper<ChecklistTemplate>()
                .orderByAsc(ChecklistTemplate::getItemNo));
    }
}
