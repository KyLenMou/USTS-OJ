package top.hcode.hoj.judge;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.CommonResult;
import top.hcode.hoj.common.ResultStatus;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.controller.JudgeController;
import top.hcode.hoj.pojo.dto.CompileDTO;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.service.JudgeService;
import top.hcode.hoj.util.Constants;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class JudgeStrategyAndCompilerFixTest {

    @Test
    public void extraProgramCompileLockIsSharedByPidAndDistinctAcrossProblems() {
        Object firstLock = Compiler.getExtraProgramCompileLock(101L);
        Object secondLock = Compiler.getExtraProgramCompileLock(101L);
        Object otherProblemLock = Compiler.getExtraProgramCompileLock(102L);

        assertNotNull(firstLock);
        assertSame(firstLock, secondLock);
        assertNotSame(firstLock, otherProblemLock);

        Object nullLock1 = Compiler.getExtraProgramCompileLock(null);
        Object nullLock2 = Compiler.getExtraProgramCompileLock(null);
        assertNotNull(nullLock1);
        assertNotSame(nullLock1, nullLock2);
    }

    @Test
    public void checkOrCompileExtraProgramThrowsSystemErrorOnUnsupportedMultiPassLanguage() throws Exception {
        JudgeStrategy judgeStrategy = new JudgeStrategy();
        LanguageConfigLoader languageConfigLoader = mock(LanguageConfigLoader.class);
        ReflectionTestUtils.setField(judgeStrategy, "languageConfigLoader", languageConfigLoader);
        when(languageConfigLoader.getLanguageConfigByName("MULTIPASS-Python")).thenReturn(null);

        Problem problem = new Problem()
                .setId(101L)
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setSpjLanguage("Python")
                .setSpjCode("print(42)");

        Method method = JudgeStrategy.class.getDeclaredMethod("checkOrCompileExtraProgram", Problem.class);
        method.setAccessible(true);

        InvocationTargetException ex = assertThrows(InvocationTargetException.class,
                () -> method.invoke(judgeStrategy, problem));
        assertTrue(ex.getCause() instanceof SystemError);
        SystemError systemError = (SystemError) ex.getCause();
        assertEquals("Unsupported multi-pass validator language:Python", systemError.getMessage());
        assertEquals("Unsupported multi-pass validator language:Python", systemError.getStderr());
    }

    @Test
    public void judgeControllerCompileMultiPassReturnsSystemErrorOnUnsupportedLanguage() throws Exception {
        JudgeController controller = new JudgeController();
        JudgeService judgeService = mock(JudgeService.class);
        ReflectionTestUtils.setField(controller, "judgeService", judgeService);
        ReflectionTestUtils.setField(controller, "judgeToken", "tok");

        String msg = "Unsupported multi-pass validator language:Python";
        doThrow(new SystemError(msg, msg, msg)).when(judgeService)
                .compileMultiPass(any(), any(), any(), any());

        CompileDTO dto = new CompileDTO();
        dto.setToken("tok");
        dto.setCode("print(42)");
        dto.setLanguage("Python");
        dto.setPid(101L);

        CommonResult<Void> result = controller.compileMultiPass(dto);
        assertEquals(ResultStatus.SYSTEM_ERROR.getStatus(), result.getStatus());
        assertEquals(msg, result.getMsg());
    }
}
