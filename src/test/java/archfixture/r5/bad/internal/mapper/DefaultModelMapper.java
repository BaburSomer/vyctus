package archfixture.r5.bad.internal.mapper;

import org.mapstruct.Mapper;

/** No componentModel: relies on the compiler argument only, violation. */
@Mapper
public interface DefaultModelMapper {
}
