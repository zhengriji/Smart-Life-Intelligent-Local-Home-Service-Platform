package com.jzo2o.market.service;

import cn.hutool.core.thread.ThreadUtil;
import com.jzo2o.redis.model.SyncMessage;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@SpringBootTest
@Slf4j
public class SyncThreadPoolTest {
    @Autowired
    @Qualifier("syncThreadPool")
    private ThreadPoolExecutor threadPoolExecutor;

    @Test
    public void testThreadPool() {
        //循环调用10次线程池的execute方法，这样就可以从线程池中获取10个线程执行传入的任务
        //i:就可以认为是当前任务对应的同步队列的编号0-9
        for (int i = 0; i < 10; i++) {
            threadPoolExecutor.execute(new RunnableSimple(i));
        }
    }

    @Autowired
    private RedisTemplate redisTemplate;

    //线程任务类
    public class RunnableSimple implements Runnable {
        //队列编号
        private int index;

        public RunnableSimple(int index) {
            this.index = index;
        }

        @Override
        public void run() {
            //1. 组装要操作的队列中的名称
            String queueName = String.format("QUEUE:COUPON:SEIZE:SYNC:{%s}", index);

            //2. 从指定的队列中扫描获取数据
            Cursor<Map.Entry<String, Object>> cursor
                    = redisTemplate.opsForHash().scan(queueName, ScanOptions.scanOptions().count(10).build());

            //3. 遍历数据转换成SyncMessage列表
            List<SyncMessage<Object>> collect = cursor.stream()
                    .map(e -> new SyncMessage<Object>(e.getKey().toString(), e.getValue(), null))
                    .collect(Collectors.toList());
            log.info("{}获取{}数据{}条", Thread.currentThread().getId(), queueName, collect.size());
            collect.stream().forEach(System.out::println);

            //4. 关闭游标
            if (cursor != null) {
                cursor.close();
            }
        }
    }
}