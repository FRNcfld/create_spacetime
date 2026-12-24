# 收集箱模型资源

- `model.json`：方块模型，可直接用 Blockbench 导入
  （File → Import → Minecraft Model）。
- 贴图目录：`assets/create_spacetime/textures/block/collection_box/`
  - `frame.png`：黄铜边框
  - `glass.png`：玻璃外壳
  - `port.png`：应力接入口（随方块朝向旋转）
  - `pyramid.png`：内部正三棱锥贴图
  - `glow.png`：内部亮紫色光点的辉光贴图
  - `shaft.png` / `shaft_end.png`：1/8 节传动杆的侧面与端面
- 方块状态：`assets/create_spacetime/blockstates/collection_box.json`
- 物品模型：`assets/create_spacetime/models/item/collection_box.json`

注意：黄铜边框、玻璃和底部接口的几何都在 `model.json` 中，Blockbench
修改后无需改 Java。内部的正三棱锥几何由
`client/CollectionBoxRenderer` 程序化绘制，只能通过替换 `pyramid.png`
修改外观；若要修改三棱锥形状，需要改渲染器代码。

几何约定（与 `create_tacz` 的军工厂模型一致）：

- 玻璃是四块侧板和一块顶板，外表面与方块边界齐平（`0/16`），正好填满
  边框留出的窗口。不要把玻璃整体内缩：内缩会在每个窗口四周留下 1 像素
  凹槽，看上去像模型的边缘有缝隙。
- 应力接口板 `StressPort` 是不透明的（`port.png` 中间不要挖透明孔），
  1/8 节短杆 `y0..2` 的上半段埋在接口板里，只露出 1 像素。
- 短杆由渲染器按 `FACING` 旋转并沿用 Create 的位置旋转偏移，才能和
  相邻传动杆的方形截面同相位。
