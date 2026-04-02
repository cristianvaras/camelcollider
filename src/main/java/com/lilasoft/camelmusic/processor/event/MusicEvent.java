/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.lilasoft.camelmusic.processor.event;

public class MusicEvent {
    public int note;
    public int velocity;
    public int duration;

    public MusicEvent(int note, int velocity, int duration) {
        this.note = note;
        this.velocity = velocity;
        this.duration = duration;
    }
}

