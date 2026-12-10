package co.com.bancolombia.ecs.application;

import co.com.bancolombia.ecs.application.filter.ReactiveLogsHandler;
import co.com.bancolombia.ecs.infra.config.timerlogger.domain.TimerLoggingUseCase;
import co.com.bancolombia.ecs.infra.config.PrintOnErrorProperties;
import co.com.bancolombia.ecs.infra.config.managementid.application.MessageIdMngUseCase;
import co.com.bancolombia.ecs.infra.config.managementid.domain.MessageIdRequestProperties;
import co.com.bancolombia.ecs.infra.config.reactivelogs.ReactiveLogsConfiguration;
import co.com.bancolombia.ecs.infra.config.sensitive.SensitiveRequestProperties;
import co.com.bancolombia.ecs.infra.config.sensitive.SensitiveResponseProperties;
import co.com.bancolombia.ecs.infra.config.service.ServiceProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ReactiveLogsConfigurationTest {

    @Test
    void shouldCreateReactiveLogsHandlerBean() {
        ServiceProperties serviceProperties = new ServiceProperties();
        serviceProperties.setName("test-service");

        SensitiveRequestProperties requestProperties = new SensitiveRequestProperties();
        requestProperties.setShow(Boolean.FALSE);

        SensitiveResponseProperties responseProperties = new SensitiveResponseProperties();
        responseProperties.setShow(Boolean.FALSE);

        PrintOnErrorProperties printOnErrorProperties = new PrintOnErrorProperties();

        MessageIdMngUseCase messageIdMngUseCase = new MessageIdMngUseCase(new MessageIdRequestProperties(null));

        ReactiveLogsConfiguration configuration = new ReactiveLogsConfiguration();
        //TODO: revisar test
        TimerLoggingUseCase timerLoggingUseCase = new TimerLoggingUseCase(null);
        ReactiveLogsHandler handler = configuration.reactiveLogsHandler(
                serviceProperties, requestProperties, responseProperties, printOnErrorProperties, messageIdMngUseCase, timerLoggingUseCase);

        assertNotNull(handler);
    }
}
