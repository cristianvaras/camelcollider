OSCdef(\camelReceiver, { |msg|
    var code = msg[1].asString;
    "Received code: ".post; code.postln; // Check if the string arrives
    code.interpret;
}, '/camelcollider');