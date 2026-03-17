package com.godalgo.solver;

public class NativeCoordinateCodec implements CoordinateCodec {
    @Override
    public CubeState faceletsToCoordinates(String facelets) {
        FaceletValidator.validate(facelets);
        throw new UnsupportedOperationException(
                "Native coordinate conversion is project-specific and requires full cubie->coordinate implementation. " +
                "Provide generated coordinate conversion tables and replace NativeCoordinateCodec."
        );
    }
}
