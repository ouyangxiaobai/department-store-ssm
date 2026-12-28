# 百货商城管理系统（Spring MVC、Spring、MyBatis）

[99源码网 · 百货商城项目介绍](https://ym.maptoface.com/archives/59016)

商城前台按分类组织商品，首页分别展示热门商品和新品。后台负责维护分类、商品和订单。本仓库保留原站业务源码与 JSP 页面，并提供一个可以单独运行的首页选品核对程序。要验证商品排序，只需准备 Java 和样例数据库。

## 原系统界面与业务流程

![原系统商城首页](store.jpg)

**商城首页**　访客从左侧分类或顶部搜索框查找商品。页面右侧的热门和新品来自两次查询，同一商品可以同时出现。会员从详情页加入购物车，核对数量后填写收货信息并提交订单。

![原系统二级分类管理](categories.jpg)

**后台分类管理**　管理员可在左侧切换一级分类、二级分类和商品管理。图中二级分类列表提供分页、编辑和删除入口。排查前台分类缺少商品时，可先核对商品与二级分类的关联。

两张图均来自原商城历史运行资料。公开版未包含原始商品图库、账号和交易数据。下文的十款模拟商品仅用于验证选品逻辑，名称和价格与图中不同。

## 代码结构

| 路径 | 阅读入口 |
| --- | --- |
| WebRoot/WEB-INF/jsp | JSP 模板，首页查看 indexnew.jsp |
| src/com/shop/controller | indexController 负责首页，cartController 和 orderController 处理购物车与订单，CategorySecondController 管理二级分类 |
| src/com/shop/serviceImpl | ProductServiceImpl 设置选品条件、排序和分页 |
| src/com/shop/mapper、po | MyBatis 映射、实体和查询条件 |
| config/spring、config/mybatis | 旧站的 Spring 和 MyBatis 配置 |
| schema.sql、demo.sql | 表结构与模拟数据 |
| src/ShelfReport.java、demo/template.html | 独立报表入口和静态页面模板 |

### 版本与配置

原站依赖 Servlet 容器。历史清单包含 Spring Core 3.2.0.M1、MyBatis 3.2.7、MyBatis-Spring 1.2.3 和 Connector/J 5.1.29，详见 [旧站依赖](legacy-dependencies.md)。原站 config/jdbc.properties 预留了数据库连接占位符。恢复站点需另行补齐组件、配置容器和资源映射，当前构建不提供完整站点启动包。

独立程序使用 pom.xml 声明的 MyBatis 3.5.19 和 Connector/J 8.0.28，编译依赖包含 Spring MVC 5.0.0.RELEASE。ShelfReport 直接读取 SHOP_URL、SHOP_USER 和 SHOP_PASSWORD，调用商品服务生成本地 HTML，无需启动 Servlet 容器。

## 在 Windows 运行离线核对页

准备 JDK 8、Maven 和隔离的 MySQL 5.7 实例。在仓库根目录打开 MySQL 客户端，用有建库权限的本地账户逐行执行以下命令。请使用全新的空库，建表脚本会重建表。

```sql
CREATE DATABASE shop_sample CHARACTER SET utf8mb4;
USE shop_sample;
SOURCE schema.sql
SOURCE demo.sql
```

为该库准备只有 SELECT 权限的本地用户。在仓库根目录用 PowerShell 执行以下命令，按提示输入该用户的凭据。首次构建需要下载依赖。

```powershell
$env:SHOP_URL = 'jdbc:mysql://127.0.0.1:3306/shop_sample?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8'
$cred = Get-Credential -Message '本地只读用户'
$env:SHOP_USER = $cred.UserName
$env:SHOP_PASSWORD = $cred.GetNetworkCredential().Password
mvn compile dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
$cp = (Get-Content target/classpath.txt -Raw).Trim()
java -cp "target/classes;$cp" ShelfReport
Remove-Item Env:SHOP_PASSWORD
Start-Process ./target/report.html
```

在生成的静态报告里依次切换各栏，确认热门为 10、08、07、02，新品为 10 至 03。数据库变化后需要再次运行 Java 程序生成报告。

## 沿着首页请求读代码

从 indexController 看起，hList 和 nList 分别传给页面的热门栏和新品栏。indexnew.jsp 还会读取 sList。核对轮播时可以直接找 slideCandidates，输入不足三条就只保留已有商品。

进入 ProductServiceImpl，findHotProduct 添加 is_hot = 1 条件，findNewProduct 不加这个条件。两条查询都按 pdate DESC 排序，本版增加 pid DESC 处理相同日期。两栏均未按库存筛选。

    热门  WHERE is_hot = 1 ORDER BY pdate DESC, pid DESC LIMIT 0, 4
    新品  ORDER BY pdate DESC, pid DESC LIMIT 0, 8

## 查不到数据时先看分页

ProductMapper.xml 的 selectByExample 引用了 fenye。ProductExample 中 beginPage 和 end 是整数，默认值为零，判断非空仍会通过。单独试查时漏掉条数，最终可能执行 LIMIT 0, 0。这里的 end 表示返回条数。核对十行样例时可多读一行，检查库里是否混入其他记录。

    example.setBeginPage(0);
    example.setEnd(11);

## 验证与排错

- 十款样本中，热门与新品有三款重合。两个栏目合计十二个位置，按商品编号去重后应剩九款。
- 连接失败时，确认运行 Java 的终端已设置三个环境变量，端口和库名与导入时一致。命令执行后会清除密码变量，再次运行需重新设置。
- 若找不到 ShelfReport，确认 Maven 构建成功并生成 target/classes 和 target/classpath.txt。模板读取失败时，从包含 demo 目录的仓库根目录执行命令。
- 本地验证覆盖编译、模拟数据查询和报表展示。原 JSP 页面、登录、支付和后台交易流程未经端到端验证。

## 源码范围与许可

src/com/shop、config 和 WebRoot 保留商城业务代码、映射及页面供阅读。src/ShelfReport.java 连接样例库并用 demo/template.html 生成报告。已在本地编译并核对六组查询展示和双栏结果。

Maven 用于编译和运行报告，不生成可直接部署的 WAR。已移除原始业务数据、用户上传、邮件配置和部分第三方组件，注册已停用，无演示登录账号。查询无结果时返回空列表。历史依赖见 legacy-dependencies.md。请仅在本地隔离环境学习。

自有代码按 MIT 许可开放，见 LICENSE。第三方代码沿用各自声明。
