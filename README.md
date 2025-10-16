# BillingRuleEngine

## 概述
BillingRuleEngine 是一个基于 Java 17 的停车计费规则引擎。项目通过可配置的时间段计费规则、全局免费时长和跨天时段处理，自动计算停车账单，并输出每日及分段明细。

## 核心特性
- **规则驱动**：支持按星期配置不同的 `PeriodPricingRule`，并自动排序与匹配。
- **跨天处理**：能够处理诸如 18:00–次日 08:00 的跨日计费区间。
- **免费时长**：可设置全局免费分钟数，自动在首段内扣减。
- **精确计费**：支持首段费用与后续阶梯式计费，金额统一四舍五入保留两位小数。
- **结果明细**：输出总费用、每日费用 (`DailyBreakdown`) 与逐段细节 (`SegmentDetail`)。

## 环境要求
- Java 17 (与 `pom.xml` 中的编译目标一致)
- Maven 3.8+

## 快速开始
```bash
# 安装依赖并构建
mvn clean package

# 在 IDE 或命令行运行示例入口
# 示例位于 src/test/java/org/oldthank/DemoMain.java
```

> 项目未引入执行插件；如需在命令行直接运行，可在 `pom.xml` 中加入 `maven-exec-plugin`，或将示例入口移动至 `src/main/java`。

## 使用示例
下面展示如何按星期定义计费规则，计算一次停车账单：

```java
ParkingRuleSet ruleSet = new ParkingRuleSet()
        .freeMinutes(30); // 全局免费 30 分钟

ruleSet.addRule(DayOfWeek.MONDAY,
        PeriodPricingRule.of("08:00:00", "18:00:00",
                60, BigDecimal.valueOf(5),
                30, BigDecimal.valueOf(2)));
ruleSet.addRule(DayOfWeek.MONDAY,
        PeriodPricingRule.of("18:00:00", "00:00:00",
                0, BigDecimal.ZERO,
                60, BigDecimal.valueOf(3)));

ParkingFeeResult result = ParkingFeeCalculator.compute(
        ruleSet,
        LocalDateTime.parse("2025-10-20T09:15:00"),
        LocalDateTime.parse("2025-10-20T20:40:00"));

System.out.println(result.totalFee);      // 总费用
System.out.println(result.daily);         // 每日汇总
System.out.println(result.segments);      // 逐段明细
```

项目自带的 `DemoMain` 提供了更完整的工作日、周末、跨天组合示例，可作为调试基准。

## 关键类说明
- `ParkingFeeCalculator`：核心计费引擎，拆分时间片段、扣减免费时长并汇总费用。
- `ParkingRuleSet`：按星期管理规则，支持新增规则与 24 小时覆盖校验。
- `PeriodPricingRule`：定义单个计费时段（含首段、跨天、阶梯计费等信息）。
- `ParkingFeeResult` / `DailyBreakdown` / `SegmentDetail`：封装输出结果，便于展示与审计。
- `FeeUtils`：金额与时长的格式化辅助工具。

## 设计要点与扩展思路
- `validate24hCoverage()` 可在联调阶段确保每日时段无空档；如果生产环境需要严格校验，可在构建规则后显式调用。
- 当前示例采用硬编码方式定义规则，未来可以引入配置文件或数据库驱动的规则加载层。
- 可以为 `ParkingFeeCalculator` 添加单元测试，覆盖免费时长耗尽、跨天、周末/工作日差异等场景，保障规则调整的稳定性。

## 许可证
项目未声明许可证，请在发布前根据实际需求补充。
