package org.mycode.userservice.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.mycode.userservice.mapper.SessionMapper;
import org.mycode.userservice.model.entity.Session;
import org.mycode.userservice.service.SessionService;
import org.springframework.stereotype.Service;


@Service
public class SessionServiceImpl extends ServiceImpl<SessionMapper, Session>
        implements SessionService {

}
