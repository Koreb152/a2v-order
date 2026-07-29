package com.a2v.server.service;

import com.a2v.server.entity.CpaMilestone;
import com.a2v.server.entity.CpaVersion;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface CpaVersionService extends IService<CpaVersion> {

    List<CpaVersion> listAll();

    CpaVersion getWithMilestones(Long versionId);

    List<CpaMilestone> getMilestonesByVersionId(Long versionId);

    Long getDefaultVersionId();

    CpaVersion saveVersion(CpaVersion version);

    void deleteVersion(Long versionId);
}
