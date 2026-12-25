import com.shop.mapper.ProductMapper;
import com.shop.po.*;
import com.shop.serviceImpl.ProductServiceImpl;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import java.util.*;
import java.util.stream.Collectors;
import java.nio.file.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class ShelfReport {
    static String escape(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
    static Set<Integer> ids(List<Product> rows) {
        return rows.stream().map(Product::getPid).collect(Collectors.toCollection(LinkedHashSet::new));
    }
    public static void main(String[] args) throws Exception {
        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver",
            System.getenv("SHOP_URL"),System.getenv("SHOP_USER"),System.getenv("SHOP_PASSWORD"));
        Environment env = new Environment("demo",new JdbcTransactionFactory(),ds);
        Configuration config = new Configuration(env);
        config.addMapper(ProductMapper.class);
        try (SqlSession session = new SqlSessionFactoryBuilder().build(config).openSession()) {
            session.getConnection().setReadOnly(true);
            ProductMapper mapper = session.getMapper(ProductMapper.class);
            ProductServiceImpl service = new ProductServiceImpl(mapper);
            List<Product> hot = service.findHotProduct();
            List<Product> fresh = service.findNewProduct();
            List<Product> slides = com.shop.controller.indexController.slideCandidates(hot);
            ProductExample all = new ProductExample();
            all.setBeginPage(0);
            all.setEnd(11);
            all.setOrderByClause("pdate DESC, pid DESC");
            List<Product> catalog = mapper.selectByExample(all);
            if (catalog.size()!=10 || !new ArrayList<>(ids(hot)).equals(Arrays.asList(10,8,7,2))
                    || !new ArrayList<>(ids(fresh)).equals(Arrays.asList(10,9,8,7,6,5,4,3)))
                throw new IllegalArgumentException("Expected the ten fixtures in demo.sql");
            if (!com.shop.controller.indexController.slideCandidates(Collections.emptyList()).isEmpty()
                    || com.shop.controller.indexController.slideCandidates(hot.subList(0,2)).size()!=2)
                throw new AssertionError("Carousel boundary");
            Set<Integer> h=ids(hot), f=ids(fresh), s=ids(slides);
            StringBuilder rows = new StringBuilder();
            for(Product p:catalog) {
                int id=p.getPid();
                rows.append("<tr data-price=\"").append(p.getShopPrice()).append("\" data-h='").append(h.contains(id)).append("' data-f='").append(f.contains(id))
                    .append("' data-s='").append(s.contains(id)).append("'><td>")
                    .append(String.format(Locale.ROOT,"P%02d",id)).append("</td><th>")
                    .append(escape(p.getPname())).append("</th><td>")
                    .append(new java.text.SimpleDateFormat("MM-dd").format(p.getPdate())).append("</td><td>")
                    .append(Integer.valueOf(1).equals(p.getIsHot())?"是":"否").append("</td>");
                for(boolean present:new boolean[]{h.contains(id),f.contains(id),s.contains(id)})
                    rows.append(present?"<td><b>入选</b></td>":"<td>—</td>");
                rows.append("</tr>");
            }
            String page=new String(Files.readAllBytes(Paths.get("demo/template.html")),UTF_8);
            Files.write(Paths.get("target/report.html"),page.replace("@ROWS@",rows).getBytes(UTF_8));
            System.out.println("Hot "+h+" / New "+f+" / Slides "+s);
        }
    }
}
