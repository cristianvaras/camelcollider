package com.lilasoft.camelmusic;

import com.lilasoft.camelmusic.processor.MidiPlaybackProcessor;
import com.lilasoft.camelmusic.processor.MidiPlaybackSequenceProcessor;
import com.lilasoft.camelmusic.processor.OpenSCHihatProcessor;
import com.lilasoft.camelmusic.processor.OpenSCKickProcessor;
import com.lilasoft.camelmusic.processor.OpenSCSynthProcessor;
import com.lilasoft.camelmusic.processor.OpenSynthProcessor;
import com.lilasoft.camelmusic.processor.RandomNoteGeneratorProcessor;
import com.lilasoft.camelmusic.processor.SuperColliderSequenceProcessor;
import org.apache.camel.BindToRegistry;
import org.apache.camel.CamelContext;
import org.apache.camel.Configuration;
import org.apache.camel.CamelConfiguration;
import org.apache.camel.builder.RouteConfigurationBuilder;
import org.apache.camel.builder.ThreadPoolProfileBuilder;
import org.apache.camel.spi.RoutePolicyFactory;
import org.apache.camel.spi.ThreadPoolProfile;
import org.apache.camel.util.concurrent.ThreadPoolRejectedPolicy;

/**
 * Class to configure the Camel application.
 */
@Configuration
public class Config implements CamelConfiguration {

    @BindToRegistry
    public MidiPlaybackProcessor midiPlayback() {
        return new MidiPlaybackProcessor();
    }

    @BindToRegistry
    public MidiPlaybackSequenceProcessor midiSequence() {
        return new MidiPlaybackSequenceProcessor();
    }

    @BindToRegistry
    public SuperColliderSequenceProcessor scSequence() throws Exception {
        return new SuperColliderSequenceProcessor();
    }

    @BindToRegistry
    public OpenSynthProcessor openSynth() {
        return new OpenSynthProcessor();
    }

    @BindToRegistry
    public OpenSCSynthProcessor scSynthSettings() {
        return new OpenSCSynthProcessor();
    }

    @BindToRegistry
    public OpenSCKickProcessor scKickSettings() {
        return new OpenSCKickProcessor();
    }

    @BindToRegistry
    public OpenSCHihatProcessor scHihatSettings() {
        return new OpenSCHihatProcessor();
    }

    @BindToRegistry
    public RandomNoteGeneratorProcessor randomNotes() {
        return new RandomNoteGeneratorProcessor();
    }

    @Override
    public void configure(CamelContext camelContext) throws Exception {
        camelContext.getShutdownStrategy().setTimeout(1);
        ThreadPoolProfile profile = new ThreadPoolProfileBuilder("scLowLatencyPool")
                .poolSize(10)
                .maxPoolSize(20)
                .maxQueueSize(0)
                .allowCoreThreadTimeOut(false)
                .rejectedPolicy(ThreadPoolRejectedPolicy.CallerRuns)
                .build();

        // 3. Register the profile into the context's ExecutorServiceManager
        camelContext.getExecutorServiceManager().registerThreadPoolProfile(profile);
    }

}
