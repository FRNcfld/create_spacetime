# 收集箱模型资源

- `model.json`：方块模型，可直接用 Blockbench 导入
  （File → Import → Minecraft Model）。
- 贴图目录：`assets/create_void/textures/block/collection_box/`
  - `frame.png`：黄铜边框
  - `glass.png`：玻璃外壳
  - `port.png`：底部应力接入口
  - `pyramid.png`：内部正三棱锥贴图
  - `glow.png`：内部亮紫色光点的辉光贴图
  - `shaft.png` / `shaft_end.png`：1/8 节传动杆的侧面与端面
- 方块状态：`assets/create_void/blockstates/collection_box.json`
- 物品模型：`assets/create_void/models/item/collection_box.json`

注意：黄铜边框、玻璃和底部接口的几何都在 `model.json` 中，Blockbench
修改后无需改 Java。内部的正三棱锥几何由
`client/CollectionBoxRenderer` 程序化绘制，只能通过替换 `pyramid.png`
修改外观；若要修改三棱锥形状，需要改渲染器代码。
