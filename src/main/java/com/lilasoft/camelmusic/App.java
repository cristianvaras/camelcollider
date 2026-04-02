package com.lilasoft.camelmusic;

import com.lilasoft.camelmusic.processor.event.MusicEvent;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.apache.camel.main.Main;

public class App {
    public static void main(String[] args) throws Exception {
        Main main = new Main(App.class);
        main.configure().withRoutesIncludePattern("routes/*.xml");
        // turn on reloading routes on code-changes
        main.configure().withRoutesReloadEnabled(true);
        main.configure().withRoutesReloadDirectory("src/main/resources");
        main.configure().withRoutesReloadPattern("routes/*.xml");
        
        new Thread(() -> {
            try {
                main.run(args);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
        
        Thread.sleep(1000);
        
        CamelContext camelContext = main.getCamelContext();
        ProducerTemplate template = camelContext.createProducerTemplate();

        MusicEvent event = new MusicEvent(60, 100, 1000);
        template.sendBody("direct:playNote", event);
    }
}
