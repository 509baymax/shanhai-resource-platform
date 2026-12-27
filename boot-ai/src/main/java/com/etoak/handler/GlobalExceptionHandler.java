package com.etoak.handler;

import com.etoak.exception.CustomException;
import com.etoak.system.vo.ResultVO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler({CustomException.class,IllegalArgumentException.class})
    public ResultVO<Void> business(Exception e){return ResultVO.failed(400,e.getMessage());}
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResultVO<Void> fields(MethodArgumentNotValidException e){
        return ResultVO.failed(400,e.getBindingResult().getAllErrors().get(0).getDefaultMessage());
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResultVO<Void> conflict(){return ResultVO.failed(409,"数据重复、格式不符或已有关联记录");}
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResultVO<Void> size(){return ResultVO.failed(400,"请上传5MB以内的图片");}
}
