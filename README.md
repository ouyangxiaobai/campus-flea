# 高校跳蚤市场管理系统

[99源码网 · 项目介绍](https://ym.maptoface.com/archives/58876)　|　Spring MVC · Spring JDBC · MyBatis · JSP · MySQL

在校园二手书列表里点一下「价格 ↑」，标价 12 元的《编译原理》居然排到了 45 元的《算法笔记》前面。继续翻页，你还可能看到首页出现过的书。这个仓库保留了这两个现象，方便把页面、请求参数和 SQL 放在一起检查。

![默认列表，显示12件，首页10件](docs/default.png)

## 项目里有什么

访客可以浏览分类和商品。会员相关源码涉及收藏、购物车、订单与论坛，管理员页面包含分类、商品和统计。此版本以访客商品列表为复现入口，六张图来自本机使用模拟数据的实际页面。没有真实账号、订单、原始上传文件或联系方式，不提供后台默认密码。

| 路径 | 用途 |
| --- | --- |
| src/main/java/LocalMarket.java | 只绑定本机地址的 Tomcat 入口 |
| src/main/java/com/controller/ProductController.java | 读取分类、排序、页码并组装查询 |
| src/main/resources/com/mapping/Product.xml | 商品筛选、排序和按编号查询 |
| src/main/webapp/productlb.jsp | 商品卡片、特价显示和分页链接 |
| schema.sql 与 demo.sql | 空表结构、3 条分类与 14 条模拟书目 |

## 从空库启动

实测环境为 Windows、JDK 21、Maven、MySQL 5.7 和 Edge。构建文件固定了 Spring 5.3.8、MyBatis 3.5.19、PageHelper 5.3.3 和内嵌 Tomcat 9.0.27。原工程为传统 Web 项目，本版改为 Maven 布局，显式保留 .do 路由，避免依赖旧版 Spring 的后缀匹配。依赖较旧，仅适合本地隔离演示。

1. 在仓库根目录打开终端，执行 mysql --default-character-set=utf8 -u 用户名 -p。使用有建库权限的本机账号，进入客户端后运行以下语句。

~~~sql
CREATE DATABASE gxtzsc_demo CHARACTER SET utf8;
USE gxtzsc_demo;
SOURCE schema.sql
SOURCE demo.sql
SELECT COUNT(*) FROM product;
SELECT COUNT(*) FROM product WHERE delstatus=0 AND issj='yes';
~~~

两次计数应为 14 和 12。脚本带固定主键，请勿重复导入。已有同名库时请换用新空库并修改下面的 DB_URL。

2. 使用仅能访问演示库的本地用户。在同一个 PowerShell 窗口执行以下命令。首次构建需要 Maven 下载依赖。

~~~powershell
$env:DB_URL='jdbc:mysql://127.0.0.1:3306/gxtzsc_demo?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8'
$env:DB_USER=Read-Host 'MySQL 用户名'
$env:DB_PASSWORD=[Net.NetworkCredential]::new('',(Read-Host 'MySQL 密码' -AsSecureString)).Password
mvn compile dependency:build-classpath "-Dmdep.outputFile=target/cp.txt"
$cp=(Get-Content target/cp.txt -Raw).Trim()
java -cp "target/classes;$cp" LocalMarket
~~~

3. 从仓库根目录启动，保留 src/main/webapp，等待服务启动后打开[商品列表](http://127.0.0.1:8082/ssm_zxncpshop/productLb.do)。访客无需登录。按 Ctrl+C 结束。端口冲突时可在 LocalMarket 后追加 8083，同时修改浏览器端口。

## 六张图复现三个问题

**第一步，核对 14、12、10。** 对照顶部截图。第 13 条已下架，第 14 条已删除，剩余 12 条。productLb 先查询全量结果 nlist，再通过 PageHelper.startPage(pageNum,10) 分页。JSP 从前者读取总件数，从后者画卡片，所以第一页能看到十本。

**第二步，点击「价格 ↑」。** [价格排序页](http://127.0.0.1:8082/ssm_zxncpshop/productLb.do?ph=price)第一本《编译原理》原价 60 元，特价 12 元。第二本《算法笔记》售价 45 元。页面突出显示特价，但 SQL 按原价降序排列。用下方查询对照两列即可复现。

~~~sql
SELECT productname, price, tprice,
       CASE WHEN tprice > 0 THEN tprice ELSE price END AS shown_price
FROM product WHERE delstatus=0 AND issj='yes'
ORDER BY price DESC;
~~~

![价格排序后，原价60元的书显示特价12元](docs/sorted.png)

**第三步，比较两种翻页方式。** 从默认首页点击下一页，链接会额外带上 ph=price。[第二页](http://127.0.0.1:8082/ssm_zxncpshop/productLb.do?pageNum=2&ph=price)出现《色彩练习》和《星图入门》。它们也在默认首页，因为首页按编号降序，翻页时却变成了按原价降序。先选价格排序再翻页就能保持相同顺序。

![价格排序第二页两本书](docs/next.png)

**第四步，限定计算机分类。** [计算机书目](http://127.0.0.1:8082/ssm_zxncpshop/productLb.do?fid=1&sid=2)有八本。fid 指一级分类二手书，sid 指二级分类。此时不带 ph，第一本是《数据结构》。

![计算机分类八本](docs/tech.png)

**第五步，仅替换 sid。** [通识读物](http://127.0.0.1:8082/ssm_zxncpshop/productLb.do?fid=1&sid=3)有四本，第一本是《建筑速写》。两类合计 12 本，与默认列表一致。

![通识读物默认顺序](docs/arts.png)

**第六步，保留分类后排序。** [通识读物按价格排序](http://127.0.0.1:8082/ssm_zxncpshop/productLb.do?fid=1&sid=3&ph=price)的价格依次为 25、18、14、10 元。这里没有特价，能单独看出箭头与降序的差异。

![通识读物价格降序](docs/rank.png)

## 调试与边界

- 若页面返回 404，请核对大小写、上下文 /ssm_zxncpshop、.do 后缀和启动目录。数据库报错时先确认环境变量是在运行 Java 的窗口中设置的。
- 若准备改进排序，先确定按原价还是页面实价排序，在分页链接保留当前排序参数，并为同价商品加稳定的编号排序。仓库保留原效果供读者对照。
- 已验证上述六个列表页面。未验证后台、登录、下单、支付与文件上传。原始邮件、支付配置、地图密钥、旧上传处理器和部分非必要素材未包含，相关功能或图片可能不可用。请勿输入真实信息或部署到公网。

## 许可

99源码网自有代码按 [MIT](LICENSE) 授权。原作者署名及第三方库、字体和其他资源的许可声明保留，各自条款适用于相应部分。
