#pragma once
#include <GL/gl.h>
#include <math.h>

static inline void gluOrtho2D(GLdouble l, GLdouble r, GLdouble b, GLdouble t) {
    glOrtho(l, r, b, t, -1.0, 1.0);
}

static inline void gluPerspective(GLdouble fovy, GLdouble aspect, GLdouble zNear, GLdouble zFar) {
    GLdouble top = zNear * tan(fovy * 0.008726646259971648);
    GLdouble right = top * aspect;
    glFrustum(-right, right, -top, top, zNear, zFar);
}

static inline int gluUnProject(GLdouble wx, GLdouble wy, GLdouble wz,
    const GLdouble model[16], const GLdouble proj[16],
    const GLint viewport[4], GLdouble *ox, GLdouble *oy, GLdouble *oz) {
    GLdouble a[4][8] = {{0}};
    GLdouble m[16], v[4], out[4];
    for (int c = 0; c < 4; ++c)
        for (int r = 0; r < 4; ++r) {
            m[c*4+r] = 0;
            for (int k = 0; k < 4; ++k)
                m[c*4+r] += proj[k*4+r] * model[c*4+k];
        }
    for (int r = 0; r < 4; ++r) {
        for (int c = 0; c < 4; ++c) a[r][c] = m[c*4+r];
        a[r][r+4] = 1.0;
    }
    for (int c = 0; c < 4; ++c) {
        int p = c;
        for (int r = c+1; r < 4; ++r)
            if (fabs(a[r][c]) > fabs(a[p][c])) p = r;
        if (fabs(a[p][c]) < 1e-15) return 0;
        if (p != c)
            for (int k = 0; k < 8; ++k) {
                GLdouble q = a[c][k]; a[c][k] = a[p][k]; a[p][k] = q;
            }
        GLdouble d = a[c][c];
        for (int k = 0; k < 8; ++k) a[c][k] /= d;
        for (int r = 0; r < 4; ++r) if (r != c) {
            d = a[r][c];
            for (int k = 0; k < 8; ++k) a[r][k] -= d * a[c][k];
        }
    }
    for (int c = 0; c < 4; ++c)
        for (int r = 0; r < 4; ++r) m[c*4+r] = a[r][c+4];
    if (!viewport[2] || !viewport[3]) return 0;
    v[0] = (wx-viewport[0])*2.0/viewport[2]-1.0;
    v[1] = (wy-viewport[1])*2.0/viewport[3]-1.0;
    v[2] = wz*2.0-1.0;
    v[3] = 1.0;
    for (int r = 0; r < 4; ++r) {
        out[r] = 0;
        for (int c = 0; c < 4; ++c) out[r] += m[c*4+r]*v[c];
    }
    if (fabs(out[3]) < 1e-15) return 0;
    *ox = out[0]/out[3]; *oy = out[1]/out[3]; *oz = out[2]/out[3];
    return 1;
}
