package com.smartbuying.agent.tool;

import com.smartbuying.llm.client.GeminiResponse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ToolDispatcherTest {

    @Mock
    private ToolRegistry toolRegistry;

    @Mock
    private AgentTool agentTool;

    @InjectMocks
    private ToolDispatcher toolDispatcher;

    @Test
    void shouldExecuteToolSuccessfully() {
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD"
        );

        GeminiResponse.FunctionCall functionCall =
            new GeminiResponse.FunctionCall(
                "call-123",
                "search_products",
                arguments
            );

        Object expectedResult = "Found products";

        when(toolRegistry.findTool("search_products"))
            .thenReturn(Optional.of(agentTool));

        when(agentTool.execute(arguments))
            .thenReturn(expectedResult);

        Object result = toolDispatcher.dispatch(functionCall);

        assertEquals(expectedResult, result);

        verify(toolRegistry).findTool("search_products");
        verify(agentTool).execute(arguments);
    }

    @Test
    void shouldThrowExceptionWhenToolDoesNotExist() {
        GeminiResponse.FunctionCall functionCall =
            new GeminiResponse.FunctionCall(
                "call-123",
                "unknown_tool",
                Map.of()
            );

        when(toolRegistry.findTool("unknown_tool"))
            .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> toolDispatcher.dispatch(functionCall)
        );

        assertEquals("Unknown tool: unknown_tool", exception.getMessage());

        verify(toolRegistry).findTool("unknown_tool");
        verifyNoInteractions(agentTool);
    }

    @Test
    void shouldThrowExceptionWhenFunctionCallIsInvalid() {
        assertThrows(
            IllegalArgumentException.class,
            () -> toolDispatcher.dispatch(null)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> toolDispatcher.dispatch(
                new GeminiResponse.FunctionCall(
                    null,
                    "search_products",
                    Map.of()
                )
            )
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> toolDispatcher.dispatch(
                new GeminiResponse.FunctionCall(
                    "call-123",
                    " ",
                    Map.of()
                )
            )
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> toolDispatcher.dispatch(
                new GeminiResponse.FunctionCall(
                    "call-123",
                    "search_products",
                    null
                )
            )
        );

        verifyNoInteractions(toolRegistry);
        verifyNoInteractions(agentTool);
    }

    @Test
    void shouldPropagateExceptionWhenToolExecutionFails() {
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD"
        );

        GeminiResponse.FunctionCall functionCall =
            new GeminiResponse.FunctionCall(
                "call-123",
                "search_products",
                arguments
            );

        RuntimeException expectedException =
            new RuntimeException("Product service unavailable");

        when(toolRegistry.findTool("search_products"))
            .thenReturn(Optional.of(agentTool));

        when(agentTool.execute(arguments))
            .thenThrow(expectedException);

        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> toolDispatcher.dispatch(functionCall)
        );

        assertSame(expectedException, exception);

        verify(toolRegistry).findTool("search_products");
        verify(agentTool).execute(arguments);
    }
}