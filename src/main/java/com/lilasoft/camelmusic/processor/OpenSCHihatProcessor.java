/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.lilasoft.camelmusic.processor;

import com.illposed.osc.OSCMessage;
import com.illposed.osc.transport.OSCPortOut;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

/**
 *
 * @author lila
 */
public class OpenSCHihatProcessor implements Processor {

    @Override
    public void process(Exchange exchange) throws Exception {
        
        String newSynthName = exchange.getProperty("synthName", String.class);
        OSCPortOut oscPort = new OSCPortOut(InetAddress.getByName("127.0.0.1"), 57110);
        exchange.setProperty("sc-"+newSynthName, oscPort);
        
        OSCPortOut oscSclang = new OSCPortOut(InetAddress.getByName("127.0.0.1"), 57120);
        // Define the SuperCollider SynthDef command.
        String scSynthDef =     
                        "SynthDef(\\"+newSynthName+", { \n" +
                        "    arg amp = 0.5, decay = 0.05;\n" +
                        "    var noise, env, sig;\n" +
                        "    noise = WhiteNoise.ar(amp: amp);\n" +
                        "    env = EnvGen.kr(Env.perc(attackTime: 0.001, releaseTime: decay, level: amp), doneAction: 2);\n" +
                        "    sig = HPF.ar(in: noise, freq: 8000) * env;\n" +
                        "    Out.ar(0, sig!2);\n" +
                        "}).add;\n";
        
        // Build the OSC message with the /stuff address.
        List<Object> args = new ArrayList<>();
        args.add(scSynthDef);
        OSCMessage interpretMsg = new OSCMessage("/camelcollider", args);
        oscSclang.send(interpretMsg);
    }
    
}
