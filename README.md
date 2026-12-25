# 百货商城｜SSM 首页选品与去重实验

[99源码网 · 百货商城项目介绍](https://ym.maptoface.com/archives/59016)

用十款模拟商品复现热门、新品和轮播的取数过程。想先看结果可直接翻阅下方七张运行图。

![百货商城双栏运行结果](docs/7.jpg)

图中六个高亮位置对应三款商品。截图来自新增的离线核对页，使用模拟数据和项目中的商品查询逻辑。原 JSP 页面、登录、支付和后台交易流程未做端到端验证。


## 在 Windows 运行离线核对页

准备 JDK 8、Maven 和隔离的 MySQL 5.7 实例。在仓库根目录打开 MySQL 客户端，用有建库权限的本地账户逐行执行以下命令。请使用全新的空库，建表脚本会重建表。

    CREATE DATABASE shop_sample CHARACTER SET utf8mb4;
    USE shop_sample;
    SOURCE schema.sql
    SOURCE demo.sql

为该库准备只有 SELECT 权限的本地用户。在仓库根目录用 PowerShell 执行以下命令，按提示输入该用户的凭据。首次构建需要下载依赖。

    $env:SHOP_URL = 'jdbc:mysql://127.0.0.1:3306/shop_sample?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8'
    $cred = Get-Credential -Message '本地只读用户'
    $env:SHOP_USER = $cred.UserName
    $env:SHOP_PASSWORD = $cred.GetNetworkCredential().Password
    mvn compile dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
    $cp = (Get-Content target/classpath.txt -Raw).Trim()
    java -cp "target/classes;$cp" ShelfReport
    Remove-Item Env:SHOP_PASSWORD
    Start-Process ./target/report.html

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

## 改一条记录验证推断

在一次性样例库把 02 的热门标记改为 0，重新生成报告。预计 01 补入热门第四位，新品保持原样。此时两栏依旧覆盖九款，只有比对编号才能发现商品发生了替换。做回归测试时应同时检查顺序和成员。
## 图 1　12 个位置，几款商品？

![选品核对 1](docs/1.jpg)

给百货商城放进十款模拟商品，每天上架一款。先在离线核对页记下编号和热门标记，再看首页两个栏目分别选中了谁。

## 图 2　热门栏按销量排吗？

![选品核对 2](docs/2.jpg)

五款商品带有热门标记。查询先筛标记，再按上架时间倒序取四款。最早上架的玻璃杯排在第五，刚好落在展示范围外。

## 图 3　新品为什么少了午餐盒？

![选品核对 3](docs/3.jpg)

新品栏按日期取前八款，编号从 10 排到 03。午餐盒虽然进了热门栏，但上架时间排在第九，所以新品栏里找不到它。

## 图 4　重复的三款在哪里？

![选品核对 4](docs/4.jpg)

把热门栏里的编号逐个拿到新品栏里找，保温瓶、台灯、折叠伞都出现了两次。马克杯只进了新品栏，正好可以用来核对。

## 图 5　轮播也选中了这三款

![选品核对 5](docs/5.jpg)

轮播候选取热门列表的前三款。这次恰好与两栏重合的商品一致。试着把最早上架的玻璃杯调到最新，再对照两组编号。

## 图 6　最后数出九款商品

![选品核对 6](docs/6.jpg)

热门四个位置，新品八个位置，有三款各重复一次。按编号去重后，首页共展示九款商品。轮播复用热门商品，不会增加种类。


## 源码范围与许可

src/com/shop、config 和 WebRoot 保留商城业务代码、映射及页面供阅读。src/ShelfReport.java 连接样例库并用 demo/template.html 生成报告。已在本地编译并核对六组查询展示和双栏结果。

Maven 用于编译和运行报告，不生成可直接部署的 WAR。已移除原始业务数据、用户上传、邮件配置和部分第三方组件，注册已停用，无演示登录账号。查询无结果时返回空列表。历史依赖见 legacy-dependencies.md。请仅在本地隔离环境学习。

自有代码按 MIT 许可开放，见 LICENSE。第三方代码沿用各自声明。
