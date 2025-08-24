package ru.vogulev.tg_miniapp_demo;


import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class TgMiniappDemoApplicationTests
{

    @Test
    void contextLoads()
    {
    }

}
