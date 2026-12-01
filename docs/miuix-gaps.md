# miuix 组件缺口

MIUIX 改造里，库没有对等控件时先记在这里，并用 Material3 降级，同时加 TODO。

## 仍使用 Material3 的地方

- 订阅页下拉刷新：继续用 `androidx.compose.material3.pulltorefresh.PullToRefreshBox`。
  miuix 0.8.8 有 `PullToRefresh`，但与现有「整页垂直滚动 + 刷新全部订阅」的组合未在本阶段对接，避免改动手势行为。
  TODO: 评估 miuix `PullToRefresh` 后替换。

## 未用 Material3 降级、但需要说明的差异

- 危险 / 成功 / 警告等语义色仍取自 `LocalInterstellarColors`（miuix 色板没有一一对应的 success/warning/danger 代币）。`MxButton` 的 Danger 样式同样用 Interstellar 的 danger 色。
- 仪表盘 `OrbitHero`、`StatusPill`、`FaceMark` 是本应用特有的视觉，没有 miuix 对等控件，已从旧玻璃组件迁出并保留绘制逻辑。`StatusPill` 表面改为 miuix 色板。
- 订阅页底部 toast（`SubscriptionsToast`）仍是页面内自定义条，未改成 miuix `Snackbar`。
- 日志行颜色按级别映射 Interstellar 语义色，等宽字体不变。

## 封装层已覆盖、无需降级的控件

MxCard / MxSwitch / MxSlider / MxDialog / MxBottomSheet / MxTopBar / MxListItem / MxSegmented / MxButton / MxTextField / MxDock / MxToggleRow / MxSectionLabel / MxHairline / MxSectionFooter / MxAppScaffold。
