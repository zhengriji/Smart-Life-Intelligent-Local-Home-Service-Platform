package com.jzo2o.orders.dispatch.test;

public class ApproveTest {
    public static void main(String[] args) {
        //定义审批链
        Handler handler = new JingLiHandler(new ZhuGuangHandler(new ZuZhangHandler(null)));
        handler.approve(3);
        handler.approve(5);
        handler.approve(7);
    }

}

//定义业务处理接口
abstract class Handler {
    //定义自己的下一级处理者
    Handler next;

    public Handler(Handler handler) {
        this.next = handler;
    }

    //定义请假审批方法
    public abstract void approve(int days);
}

//组长审批类
class ZuZhangHandler extends Handler {
    public ZuZhangHandler(Handler handler) {
        super(handler);
    }

    @Override
    public void approve(int days) {
        if (days <= 3) {
            System.out.println("组长审批,允许请假");
        } else {
            next.approve(days);
        }
    }
}

//主管审批类
class ZhuGuangHandler extends Handler {
    public ZhuGuangHandler(Handler handler) {
        super(handler);
    }

    @Override
    public void approve(int days) {
        if (days > 3 && days <= 5) {
            System.out.println("主管审批,允许请假");
        } else {
            next.approve(days);
        }
    }
}

//经理审批类
class JingLiHandler extends Handler {
    public JingLiHandler(Handler handler) {
        super(handler);
    }

    @Override
    public void approve(int days) {
        if (days > 5) {
            System.out.println("经理审批,允许请假");
        } else {
            next.approve(days);
        }
    }
}