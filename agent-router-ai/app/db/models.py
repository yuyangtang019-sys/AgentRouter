from sqlalchemy import Column, BigInteger, String, Integer, DateTime
from sqlalchemy.orm import DeclarativeBase
from datetime import datetime


class Base(DeclarativeBase):
    pass


class SmartLightConfig(Base):
    """Mirrors the Java SmartLightConfigEntity / smart_light_config table."""

    __tablename__ = "smart_light_config"

    id = Column(BigInteger, primary_key=True)
    name = Column(String(255))
    identifier = Column(String(255))
    data_type = Column("data_type", String(255))
    description = Column(String(1024))
    create_time = Column("create_time", DateTime, default=datetime.now)
    update_time = Column("update_time", DateTime, onupdate=datetime.now)
    deleted = Column(Integer, default=0)


class SmartKnowledgeEntry(Base):
    """Mirrors the Java SmartKnowledgeEntryEntity / smart_knowledge_entry table."""

    __tablename__ = "smart_knowledge_entry"

    id = Column(BigInteger, primary_key=True)
    user_id = Column(String(64))
    title = Column(String(255))
    type = Column(Integer)
    category = Column(Integer)
    tags = Column(String(255))
    content = Column(String(5000))
    file_url = Column(String(512))
    source = Column(String(255))
    vector_count = Column(Integer, default=0)
    create_time = Column("create_time", DateTime)
    update_time = Column("update_time", DateTime)
    deleted = Column(Integer, default=0)
