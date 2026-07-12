# Create Aeronautics: Sea-Level Sails

这是一个面向 **Minecraft 1.21.1 / NeoForge** 的 Create Aeronautics 附属模组。

组装成 Sable 物理结构后，水平放置的风帆会在指定高度及以下产生恒定的世界向上推力。每张风帆的推力与截止高度都可以在服务端配置中调整。

## 行为

- 识别 Create 普通及染色风帆；空风帆框架不会产生额外推力。
- 仅当风帆平面水平（局部法线为 Y 轴）时生效。
- 仅对已组装的 Sable 主物理结构生效；不会给普通世界方块或旋转中的 Create 轴承结构额外推力，避免把螺旋桨风帆重复计算。
- 高度按风帆中心变换后的世界 Y 坐标判断。
- 推力始终指向世界上方。多张生效风帆会在它们的几何中心合并为等效力，保留相同的总力和力矩。

## 配置

首次载入世界后生成：

```text
saves/<世界名>/serverconfig/sea_level_sails-server.toml
```

默认值：

```toml
[physics]
    # 每张风帆产生的恒定向上力，Sable 单位为 pN
    thrustPerSail = 11.0

    # 风帆中心可以产生推力的最大世界 Y 坐标
    maximumThrustHeight = 63.5
```

`63.5` 会包含放在方块层 `Y=63` 的风帆（其中心为 `Y=63.5`）。`11 pN` 在 Sable 默认重力下约可平衡 `1 kpg` 质量；将推力设为 `0` 可关闭附加推力。

## 依赖

- Minecraft `1.21.1`
- NeoForge `21.1.228+`
- Create `6.0.10`
- Create Aeronautics `1.3.x`
- Sable `2.x`

客户端和服务端都需要安装本模组及上述依赖。

## 构建

需要 Java 21：

```powershell
.\gradlew.bat build
```

产物位于 `build/libs/sea_level_sails-1.0.0.jar`。
