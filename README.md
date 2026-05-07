# Mock Server - 多端口多接口HTTP响应模拟服务

一个基于 Vert.x 框架构建的轻量级 Mock 服务器，支持多端口、多接口配置，前端页面采用现代化的 TailwindCSS 设计。

## 🎯 功能特性

- 🔌 **多端口支持** - 可同时监听多个HTTP端口
- 🛤️ **多接口配置** - 每个端口可配置多个API路径
- 📝 **自定义响应** - 支持配置响应状态码、响应头、响应体
- 🎨 **现代化UI** - 采用 TailwindCSS 构建的卡片式管理界面
- ⚡ **在线测试** - 内置接口测试功能，无需外部工具
- 📥 **配置导入/导出** - 支持将配置导出为JSON文件，服务重启后可重新导入
- 🌐 **CORS支持** - 自动支持跨域请求

## 🛠️ 技术栈

- **后端**: Java 11+ / Vert.x 4.5.x
- **前端**: HTML5 / TailwindCSS 3 / Vanilla JavaScript
- **构建工具**: Maven 3.6+

## 🚀 快速开始

### 环境要求

- JDK 11 或更高版本
- Maven 3.6+

### 构建项目

```bash
cd mock-server
mvn clean package
```

### 启动服务

**方式一：运行打包后的JAR**
```bash
java -jar target/mock-server-1.0.0.jar
```

**方式二：使用Maven运行**
```bash
mvn exec:java "-Dexec.mainClass=com.example.mockserver.MockServer"
```

### 访问服务

- **前端管理页面**: http://localhost:8080
- **API基础地址**: http://localhost:8080/api

## 📖 使用指南

### 创建端口

1. 点击页面顶部的 **"添加端口"** 按钮
2. 输入端口号（如 8081）
3. 点击 **"保存"** 完成创建

### 添加接口

1. 在对应端口卡片中，点击 **"添加接口"** 按钮
2. 配置接口信息：
   - **请求方法**: GET / POST / PUT / DELETE
   - **接口路径**: 例如 `/api/users`
   - **响应状态码**: 例如 200 / 404 / 500
   - **响应头**: 自定义HTTP响应头（JSON格式）
   - **响应体**: JSON格式的响应内容
3. 点击 **"保存"** 完成配置

### 测试接口

1. 在接口卡片上点击 **"测试"** 按钮
2. 在弹出的测试面板中查看请求信息
3. 点击 **"发送请求"** 查看实际响应
4. 可以查看响应状态码、响应头、响应体和耗时

### 编辑/删除接口

- **编辑**: 点击接口卡片的 **"编辑"** 按钮
- **删除**: 点击接口卡片的 **"删除"** 按钮

### 删除端口

- 点击端口卡片顶部的 **×** 按钮
- 注意：删除端口会同时删除其下所有接口配置

### 导出配置

1. 点击页面顶部的 **"导出配置"** 按钮
2. 浏览器会自动下载 `mock-server-config.json` 文件
3. 文件包含所有端口和接口的完整配置

### 导入配置

1. 点击页面顶部的 **"导入配置"** 按钮
2. 选择之前导出的 `mock-server-config.json` 文件
3. 系统会自动导入配置并启动端口
4. 已存在的端口不会被覆盖

## 🔌 API 接口

### 端口管理

| 接口 | 方法 | 描述 |
|------|------|------|
| `/api/ports` | GET | 获取所有端口配置 |
| `/api/ports` | POST | 创建新端口 |
| `/api/ports/{port}` | DELETE | 删除端口 |

### 接口管理

| 接口 | 方法 | 描述 |
|------|------|------|
| `/api/ports/{port}/routes` | GET | 获取端口下的所有接口 |
| `/api/ports/{port}/routes` | POST | 添加接口 |
| `/api/ports/{port}/routes/{id}` | PUT | 更新接口 |
| `/api/ports/{port}/routes/{id}` | DELETE | 删除接口 |

### 配置导入/导出

| 接口 | 方法 | 描述 |
|------|------|------|
| `/api/export` | POST | 导出所有配置为JSON文件 |
| `/api/import` | POST | 导入JSON配置文件 |

### API 使用示例

#### 创建端口

```bash
curl -X POST http://localhost:8080/api/ports \
  -H "Content-Type: application/json" \
  -d '{"port": 8081}'
```

#### 添加接口

```bash
curl -X POST http://localhost:8080/api/ports/8081/routes \
  -H "Content-Type: application/json" \
  -d '{
    "method": "GET",
    "path": "/api/users",
    "statusCode": 200,
    "headers": {"Content-Type": "application/json"},
    "responseBody": "{\"users\": [{\"id\": 1, \"name\": \"张三\"}]}"
  }'
```

#### 测试接口

```bash
curl http://localhost:8081/api/users
```

#### 导出配置

```bash
curl -X POST http://localhost:8080/api/export -o mock-server-config.json
```

#### 导入配置

```bash
curl -X POST http://localhost:8080/api/import \
  -H "Content-Type: application/json" \
  -d @mock-server-config.json
```

## 📁 项目结构

```
mock-server/
├── pom.xml                                          # Maven 配置文件
├── README.md                                        # 项目说明文档
├── src/
│   └── main/
│       ├── java/com/example/mockserver/
│       │   ├── MockServer.java                       # 主服务类（启动入口）
│       │   └── RouteConfig.java                      # 接口配置数据类
│       └── resources/
│           └── web/
│               └── index.html                        # 前端管理页面
└── target/
    └── mock-server-1.0.0.jar                        # 构建产物（可执行JAR）
```

## 📋 配置文件格式

导出的配置文件格式如下：

```json
{
  "version": "1.0",
  "exportTime": "Wed May 07 12:00:00 CST 2026",
  "ports": [
    {
      "port": 8081,
      "routes": [
        {
          "id": "uuid-xxx",
          "path": "/api/users",
          "method": "GET",
          "statusCode": 200,
          "responseBody": "{\"message\": \"Hello World\"}",
          "headers": {
            "Content-Type": "application/json",
            "X-Custom-Header": "value"
          }
        }
      ]
    }
  ]
}
```

## ⚠️ 注意事项

1. **数据存储**: 所有配置存储在内存中，服务重启后数据会丢失。建议定期导出配置文件
2. **端口占用**: 确保选择的端口未被其他程序占用（如8080默认端口）
3. **CORS**: 服务已配置CORS，支持跨域请求，无需额外配置
4. **防火墙**: 确保防火墙允许相关端口的访问
5. **导入冲突**: 导入时，已存在的端口会被跳过，不会覆盖

## 💡 扩展开发

如需添加更多功能，可以考虑：

- ✅ 添加请求日志记录
- ✅ 支持请求参数匹配
- ✅ 添加响应延迟配置
- ✅ 添加导入/导出配置功能（已实现）
- ✅ 添加用户认证

## 📝 更新日志

### v1.0.0 (2026-05-07)

- ✅ 多端口HTTP服务支持
- ✅ 多接口配置管理
- ✅ 自定义响应状态码、响应头、响应体
- ✅ 现代化TailwindCSS前端界面
- ✅ 在线接口测试功能
- ✅ 配置导入/导出功能
- ✅ CORS跨域支持

## 📄 License

MIT License

---

**Mock Server** - 让API模拟变得简单！