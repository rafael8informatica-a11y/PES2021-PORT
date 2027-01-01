package com.pes2021.port

import android.content.Context
import android.opengl.GLSurfaceView
import android.opengl.GLES30
import java.util.concurrent.atomic.AtomicLong
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Android-owned OpenGL ES surface smoke probe.
 * This validates that the app can create and present frames on a SurfaceView.
 * It is NOT a Wine/D3D translation layer and must never mark game graphics ready.
 */
class GraphicsSurfaceProbe(context: Context) : GLSurfaceView(context) {
    private val frames = AtomicLong(0)
    @Volatile private var lastError: String? = null

    init {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = false
        setRenderer(object : Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                GLES30.glClearColor(0.035f, 0.075f, 0.12f, 1f)
                lastError = null
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                GLES30.glViewport(0, 0, width, height)
            }

            override fun onDrawFrame(gl: GL10?) {
                GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
                val error = GLES30.glGetError()
                lastError = if (error == GLES30.GL_NO_ERROR) null else "glGetError=0x${error.toString(16)}"
                frames.incrementAndGet()
            }
        })
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun diagnostic(): String = buildString {
        append("SurfaceView OpenGL ES 3: ativo\n")
        append("Frames desenhados: ${frames.get()}\n")
        append("Erro EGL/GL: ${lastError ?: "nenhum erro reportado"}\n")
        append("Limite: teste de superfície Android apenas; não recebe frames do Wine e não traduz Direct3D.")
    }
}
