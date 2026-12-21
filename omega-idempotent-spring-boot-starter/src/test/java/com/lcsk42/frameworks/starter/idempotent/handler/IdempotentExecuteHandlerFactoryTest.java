package com.lcsk42.frameworks.starter.idempotent.handler;

import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.idempotent.enums.IdempotentSceneEnum;
import com.lcsk42.frameworks.starter.idempotent.enums.IdempotentTypeEnum;
import com.lcsk42.frameworks.starter.idempotent.impl.param.IdempotentParamService;
import com.lcsk42.frameworks.starter.idempotent.impl.spel.IdempotentSpELByMQExecuteHandler;
import com.lcsk42.frameworks.starter.idempotent.impl.spel.IdempotentSpELByRestAPIExecuteHandler;
import com.lcsk42.frameworks.starter.idempotent.impl.token.IdempotentTokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class IdempotentExecuteHandlerFactoryTest {

    private GenericApplicationContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.close();
        }
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void resolvesHandlersBySceneAndType() {
        IdempotentParamService paramService = mock(IdempotentParamService.class);
        IdempotentTokenService tokenService = mock(IdempotentTokenService.class);
        IdempotentSpELByRestAPIExecuteHandler restHandler =
                mock(IdempotentSpELByRestAPIExecuteHandler.class);
        IdempotentSpELByMQExecuteHandler mqHandler =
                mock(IdempotentSpELByMQExecuteHandler.class);

        context = new GenericApplicationContext();
        context.registerBean(IdempotentParamService.class, () -> paramService);
        context.registerBean(IdempotentTokenService.class, () -> tokenService);
        context.registerBean(IdempotentSpELByRestAPIExecuteHandler.class, () -> restHandler);
        context.registerBean(IdempotentSpELByMQExecuteHandler.class, () -> mqHandler);
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        assertThat(IdempotentExecuteHandlerFactory.getInstance(IdempotentSceneEnum.RESTAPI,
                IdempotentTypeEnum.PARAM)).isSameAs(paramService);
        assertThat(IdempotentExecuteHandlerFactory.getInstance(IdempotentSceneEnum.RESTAPI,
                IdempotentTypeEnum.TOKEN)).isSameAs(tokenService);
        assertThat(IdempotentExecuteHandlerFactory.getInstance(IdempotentSceneEnum.RESTAPI,
                IdempotentTypeEnum.SPEL)).isSameAs(restHandler);
        assertThat(IdempotentExecuteHandlerFactory.getInstance(IdempotentSceneEnum.MQ,
                IdempotentTypeEnum.SPEL)).isSameAs(mqHandler);
    }
}
