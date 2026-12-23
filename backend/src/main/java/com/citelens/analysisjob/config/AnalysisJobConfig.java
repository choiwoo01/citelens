/*
 * @citelens-id: CL-JOB-CFG-001
 * @citelens-feature: analysisjob
 * @citelens-layer: config
 * @citelens-pattern: BeanConfig
 * @citelens-role: Outbox 스케줄링 활성화 설정
 * @citelens-reqs: FR-502
 * @citelens-doc: docs/code-map/modules/analysisjob/CL-JOB-CFG-001.md
 * @citelens-depends-on: none
 */
package com.citelens.analysisjob.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class AnalysisJobConfig {}
