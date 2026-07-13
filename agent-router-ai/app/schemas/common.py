from typing import Generic, Optional, TypeVar

from pydantic import BaseModel

T = TypeVar("T")


class R(BaseModel, Generic[T]):
    """Mirrors Java's com.volunteer.common.core.domain.R<T>"""

    code: int = 200
    msg: str = "操作成功"
    data: Optional[T] = None

    @classmethod
    def ok(cls, data: T) -> "R[T]":
        return cls(code=200, msg="操作成功", data=data)

    @classmethod
    def fail(cls, msg: str = "操作失败") -> "R[None]":
        return cls(code=500, msg=msg, data=None)
