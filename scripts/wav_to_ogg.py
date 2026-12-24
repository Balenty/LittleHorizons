"""Converts a WAV file to mono OGG Vorbis with the encoder that comes with Blender.

Usage: blender -b --factory-startup --python scripts/wav_to_ogg.py -- in.wav out.ogg
"""
import sys

import aud

source, target = sys.argv[sys.argv.index("--") + 1:]
aud.Sound(source).write(target, 44100, aud.CHANNELS_MONO, aud.FORMAT_S16, aud.CONTAINER_OGG, aud.CODEC_VORBIS, 96000)
