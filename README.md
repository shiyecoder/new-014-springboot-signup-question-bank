# 基于SpringBoot+Vue的职业资格考证报名与题库训练系统

**项目编号** `NEW-014`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-014，基于SpringBoot+Vue的职业资格考证报名与题库训练系统」。具体材料以回复为准。

## 项目简介

把报名审核、缴费、准考证、题库练习、模拟考试、成绩查询串起来，机构可按班级追踪学习进度与通过率，考生在一个入口完成全流程。

职业资格考证的考生分散，报名材料审核靠邮件来回，缴费和准考证发放也对不上。刷题软件和报名系统是两套，学习数据无法反馈到培训机构的通过率分析上。

#### 适用角色

- **考生**　报名、上传材料、缴费、刷题、模考、查成绩。
- **审核员**　材料审核、退回补正、批量导入成绩。
- **机构管理员**　考试计划、题库维护、通过率统计。

#### 核心功能

**报名审核**

- **在线报名**　按计划要求上传材料，格式与大小校验。
- **逐项核对**　材料清单打勾，缺项一键退回。
- **批量审核**　同批次材料齐全的可批量通过。

**题库训练**

- **章节练习**　按知识点刷题，即时判对错。
- **错题本**　自动收录错题，支持重做。
- **模拟考试**　按真实时长与题量组卷，交卷出分。

**成绩与统计**

- **成绩录入**　Excel 批量导入，支持复核。
- **通过率**　按工种、等级、批次统计。
- **学情报告**　练习量、正确率、薄弱知识点。

#### 业务流程与规则

**核心业务流程**

机构发布考试计划（工种、等级、时间、费用、材料清单）。考生在线报名并上传学历、工作证明等材料。审核员逐项核对，退回补正或通过。通过后缴费，系统生成准考证。考生在题库练习与模拟考试，记录错题。考试结束录入成绩，考生查询并生成学习报告。

**关键业务规则**

模拟考试交卷后 10 分钟内可申诉重判一次。成绩录入后需复核才对外发布。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **考试计划**　相关记录包括考试名称、工种、等级、考试日期、费用、材料清单、未开始、报名中、已截止。
- **报名记录**　相关记录包括考试计划、姓名、身份证号、手机号、材料文件 ID、待审、通过、退回、审核意见。
- **题库**　相关记录包括工种、等级、单选、多选、判断、题干、选项 JSON、正确答案、解析。
- **练习记录**　相关记录包括考生、题目、作答、是否正确、耗时。
- **成绩**　相关记录包括报名、理论分、实操分、是否通过、证书编号。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用考试计划、报名记录、题库定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-014/10.jpg)

### 功能要点

- 报名审核

- 题库训练

- 成绩与统计

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-014」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
