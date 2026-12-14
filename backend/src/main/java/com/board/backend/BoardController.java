package com.board.backend;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boards")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    @GetMapping
    public List<BoardDTO> list(@RequestParam(defaultValue = "1") int page){
        return boardService.list(page);
    }

    @GetMapping("/count")
    public int count(){
        return boardService.count();
    }

    @GetMapping("/{boardNo}")
    public BoardDTO detail(@PathVariable Long boardNo){
        return boardService.selectById(boardNo);
    }

    @GetMapping("/{boardNo}/tree")
    public List<BoardDTO> tree(@PathVariable Long boardNo){
        return boardService.tree(boardNo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BoardDTO createRoot(@RequestBody BoardDTO boardDTO){
        return boardService.createRoot(boardDTO);
    }

    @PostMapping("/{parentNo}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public BoardDTO createReply(@PathVariable Long parentNo, @RequestBody BoardDTO boardDTO){
        return boardService.createReply(parentNo, boardDTO);
    }


    }
