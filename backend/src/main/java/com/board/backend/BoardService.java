package com.board.backend;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BoardService {

    private final BoardMapper boardMapper;

    public BoardDTO createRoot(BoardDTO boardDTO){
        boardDTO.setParentNo(null);
        return save(boardDTO);
    }

    public BoardDTO createReply(Long parentNo, BoardDTO boardDTO){
        selectById(parentNo);                    // 부모가 없으면 여기서 404
        boardDTO.setParentNo(parentNo);
        return save(boardDTO);
    }

    private BoardDTO save(BoardDTO boardDTO){
        validate(boardDTO);
        boardMapper.create(boardDTO);
        return selectById(boardDTO.getBoardNo());
    }

    private void validate(BoardDTO boardDTO){
        // 제목이 null이면 빈 글자 아니면 앞뒤 공백을 지움
        String title = boardDTO.getTitle() == null ? "": boardDTO.getTitle().strip();
        if(title.length() <1 || title.length()>100){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "제목은 1~100자 사이여야 합니다");
        }

        String username = boardDTO.getUsername() == null ? "":boardDTO.getUsername().strip();
        if(username.length()<1 || username.length()>30){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "작성자는 1~30자 사이여야 합니다");
        }

        String content = boardDTO.getContent() == null ? "":boardDTO.getContent().strip();
        if(content.length()<1 || content.length()>5000){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내용은 1~5000자 사이여야 합니다");
        }
        boardDTO.setTitle(title);
        boardDTO.setUsername(username);
        boardDTO.setContent(content);
    }

    public List<BoardDTO> tree(Long boardNo){
        BoardDTO boardDTO = selectById(boardNo);
        return boardMapper.tree(boardNo);
    }

    public List<BoardDTO> list(int page){
        if(page<1){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호는 1 이상이어야 합니다.");
        }
        // 한 페이지 10개. 1페이지는 0개, 2페이지는 10개를 건너뛴다
        return boardMapper.list(10, (page - 1) * 10);
    }

    public int count(){
        return boardMapper.count();
    }

    public BoardDTO selectById(Long boardNo){

        BoardDTO boardDTO = boardMapper.selectById(boardNo);

        if(boardDTO==null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "없는 글입니다. (번호: "+ boardNo +")");
        }
        return boardDTO;
    }


}
