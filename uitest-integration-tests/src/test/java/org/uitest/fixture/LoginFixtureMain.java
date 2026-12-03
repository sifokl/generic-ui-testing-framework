package org.uitest.fixture;

public final class LoginFixtureMain {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected fixture port");
        var fixture = new LoginFixture(Integer.parseInt(args[0]));
        Runtime.getRuntime().addShutdownHook(new Thread(fixture::close));
        System.out.println(fixture.origin());
        new java.util.concurrent.CountDownLatch(1).await();
    }
}
