package com.smartbuying.agent.tool;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ToolRegistryTest {

    @Test
    void shouldRegisterAvailableTools() {
        // Arrange
        AgentTool searchProductsTool = mock(AgentTool.class);

        when(searchProductsTool.getName())
            .thenReturn("search_products");

        ToolRegistry registry = new ToolRegistry(
            List.of(searchProductsTool)
        );

        // Act
        var result = registry.findTool("search_products");

        // Assert
        assertTrue(result.isPresent());
        assertSame(searchProductsTool, result.get());
    }

    @Test
    void shouldReturnEmptyWhenToolDoesNotExist() {
        // Arrange
        AgentTool searchProductsTool = mock(AgentTool.class);

        when(searchProductsTool.getName())
            .thenReturn("search_products");

        ToolRegistry registry = new ToolRegistry(
            List.of(searchProductsTool)
        );

        // Act
        var result = registry.findTool("unknown_tool");

        // Assert
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRegisterMultipleTools() {
        // Arrange
        AgentTool searchProductsTool = mock(AgentTool.class);
        AgentTool compareProductsTool = mock(AgentTool.class);

        when(searchProductsTool.getName())
            .thenReturn("search_products");

        when(compareProductsTool.getName())
            .thenReturn("compare_products");

        ToolRegistry registry = new ToolRegistry(
            List.of(searchProductsTool, compareProductsTool)
        );

        // Act & Assert
        assertTrue(registry.findTool("search_products").isPresent());
        assertTrue(registry.findTool("compare_products").isPresent());
        assertEquals(2, registry.getAllTools().size());
    }

    @Test
    void shouldThrowExceptionWhenToolNamesAreDuplicated() {
        // Arrange
        AgentTool firstTool = mock(AgentTool.class);
        AgentTool secondTool = mock(AgentTool.class);

        when(firstTool.getName()).thenReturn("search_products");
        when(secondTool.getName()).thenReturn("search_products");

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> new ToolRegistry(List.of(firstTool, secondTool))
        );

        assertEquals("Duplicate tool name: search_products", exception.getMessage());
    }
}