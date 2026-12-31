package gu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Mapper 인터페이스와 SQL(sql/*.xml)이 서로 맞는지 DB 없이 확인한다.
 */
class MapperXmlTest {

    @Test
    @DisplayName("Mapper의 메서드마다 SQL이 있고, 쓰지 않는 SQL이 없다")
    void match() throws Exception {
        Configuration config = new Configuration();
        for (Resource xml : new PathMatchingResourcePatternResolver().getResources("classpath:/sql/*.xml")) {
            try (InputStream in = xml.getInputStream()) {
                new XMLMapperBuilder(in, config, xml.toString(), config.getSqlFragments()).parse();
            }
        }
        // 나중에 읽은 파일을 include한 SQL까지 마저 처리하고, 잘못된 include가 있으면 여기에서 실패한다
        Set<String> statements = new TreeSet<String>(config.getMappedStatementNames().stream().filter(id -> id.contains(".") && !id.endsWith("!selectKey")).toList());

        Set<String> methods = new TreeSet<String>();
        List<Class<?>> mappers = config.getMapperRegistry().getMappers().stream().<Class<?>>map(type -> type).toList();
        assertTrue(mappers.size() >= 19, "namespace가 Mapper 인터페이스의 이름과 다른 XML이 있습니다: " + mappers);
        for (Class<?> mapper : mappers) {
            assertTrue(mapper.isAnnotationPresent(Mapper.class), mapper + "에 @Mapper가 없으면 등록되지 않습니다.");
            for (var method : mapper.getMethods()) {
                assertTrue(methods.add(mapper.getName() + "." + method.getName()), "MyBatis는 이름이 같은 메서드를 구분하지 못합니다: " + method);
            }
        }
        assertEquals(methods, statements);
    }
}
