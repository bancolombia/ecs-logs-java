package co.com.bancolombia.ecs.application;

import co.com.bancolombia.ecs.application.filter.ImperativeLogsHandler;
import co.com.bancolombia.ecs.application.usecase.ClassTimerLoggingUseCase;
import co.com.bancolombia.ecs.infra.config.PrintOnErrorProperties;
import co.com.bancolombia.ecs.infra.config.managementid.application.MessageIdMngUseCase;
import co.com.bancolombia.ecs.infra.config.managementid.domain.MessageIdRequestProperties;
import co.com.bancolombia.ecs.infra.config.sensitive.SensitiveRequestProperties;
import co.com.bancolombia.ecs.infra.config.sensitive.SensitiveResponseProperties;
import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import co.com.bancolombia.ecs.infra.logger.ImperativeClassTimerLogger;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ImperativeLogsConfigurationTest {

    @Test
    void shouldCreateImperativeLogsHandlerBean() {
        ServiceProperties serviceProperties = new ServiceProperties();
        serviceProperties.setName("test-service");

        SensitiveRequestProperties requestProperties = new SensitiveRequestProperties();
        requestProperties.setShow(Boolean.FALSE);

        SensitiveResponseProperties responseProperties = new SensitiveResponseProperties();
        responseProperties.setShow(Boolean.FALSE);

        PrintOnErrorProperties printOnErrorProperties = new PrintOnErrorProperties();

        MessageIdMngUseCase messageIdMngUseCase = new MessageIdMngUseCase(new MessageIdRequestProperties(null));

        ClassTimerLoggingUseCase classTimerLoggingUseCase = new ClassTimerLoggingUseCase(new ImperativeClassTimerLogger("TEST", Duration.ofSeconds(5)));
        ImperativeLogsConfiguration configuration = new ImperativeLogsConfiguration();
        ImperativeLogsHandler handler = configuration.imperativeLogsHandler(
                serviceProperties, requestProperties, responseProperties, printOnErrorProperties, messageIdMngUseCase, classTimerLoggingUseCase);

        assertNotNull(handler);
    }
}
